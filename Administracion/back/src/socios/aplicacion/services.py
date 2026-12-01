"""
Socios y membresías (HU-057): alta con su membresía, edición, renovación y estado de la cuenta.

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- Alcance por sede (HU-006): la gerencia general ve y gestiona todos los socios; un jefe de sede,
  solo los de su sede, y los inscribe en ella.
- El DNI y el correo no se repiten. Si pertenecen a un socio con la membresía vencida, en vez de crear otra
  cuenta se ofrece renovar la suya (respuesta 409 SOCIO_RENOVABLE con su identificador).
- Al guardar, se le envía al correo un código para activar su cuenta y crear su contraseña; desde entonces
  entra con su correo y su contraseña (HU-002). Al reactivar una cuenta que aún no activó, o al cambiarle el
  correo, se le envía otro código y debe activarla (de nuevo).
- Sin transacciones en MongoDB: si un paso falla se deshace lo anterior a mano.
"""
import logging
import math
import operator
from datetime import date, timedelta
from functools import reduce
from typing import Any

from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import ConflictoException, DatoDuplicado, OperacionNoPermitida, RecursoNoEncontrado, SinPermiso
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from parametros.aplicacion import services as parametros
from parametros.dominio.catalogo import CLAVE_DIAS_AVISO_VENCIMIENTO, CLAVE_SOCIO_INACTIVO_DIAS
from planes.aplicacion import services as planes
from planes.persistencia.models import Plan
from sedes.aplicacion import services as sedes
from sedes.persistencia.models import Sede

from socios.persistencia import cuenta_app
from socios.dominio import estados, fechas
from socios.persistencia.models import Membresia, MotivoSolicitud, SolicitudCodigoSocio, Socio, TipoMembresia

registro = logging.getLogger("socios")

POR_PAGINA = 10
CAMPOS_DATOS = ("nombres", "apellidos", "dni", "correo", "telefono")
NOMBRES_CAMPOS = {"nombres": "nombres", "apellidos": "apellidos", "dni": "DNI", "correo": "correo",
                  "telefono": "teléfono", "sede_id": "sede"}
LARGO_VALOR_BITACORA = 200
MENSAJE_SIN_SEDES = "Aún no hay sedes activas. Primero registra una sede en Sedes."


class SocioRenovable(ConflictoException):
    """El DNI o el correo es de un socio con la membresía vencida: se ofrece renovar en lugar de crear otra cuenta."""

    codigo = "SOCIO_RENOVABLE"
    mensaje = "Este socio ya está registrado y su membresía venció. Puedes renovarla."

    def __init__(self, campo, mensaje_campo, socio: Socio):
        super().__init__(errores={campo: [mensaje_campo], "socio": [socio.identificador]})


# Utilidades internas
def dias_aviso() -> int:
    return parametros.obtener_valor(CLAVE_DIAS_AVISO_VENCIMIENTO)


def dias_inactividad() -> int:
    """Días sin asistir para marcar al socio como "sin asistir" (parámetro "Inactividad del socio")."""
    return parametros.obtener_valor(CLAVE_SOCIO_INACTIVO_DIAS)


def _sede_de_alcance(cuenta):
    """None si la cuenta ve todas las sedes; si no, el id de su sede."""
    return None if es_general(cuenta) else cuenta.sede_id


def _de_alcance(cuenta):
    sede_id = _sede_de_alcance(cuenta)
    return Socio.objects.all() if sede_id is None else Socio.objects.filter(sede_id=sede_id)


def _obtener(identificador, cuenta) -> Socio:
    codigo = extraer_codigo(identificador)
    socio = Socio.objects.filter(codigo=codigo).first() if codigo else None
    if socio is None:
        raise RecursoNoEncontrado("El socio no existe.")
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None and socio.sede_id != sede_id:
        raise SinPermiso()
    return socio


def _resolver_sede(cuenta, identificador_sede) -> Sede:
    """
    General: la sede que elige (activa). De sede: siempre la suya, y debe estar activa (una sede inactiva no recibe
    socios nuevos, HU-010).
    """
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None:
        sede = Sede.objects.filter(pk=sede_id, eliminada=False, activa=True).first()
        if sede is None:
            raise OperacionNoPermitida("Tu sede está inactiva: no se pueden inscribir socios en ella.")
        if identificador_sede and extraer_codigo(identificador_sede) != sede.codigo:
            raise SinPermiso("Solo puedes inscribir socios en tu sede.")
        return sede
    if not identificador_sede:
        raise ValidationError({"sede": ["Elige la sede." if sedes.hay_sedes_activas() else MENSAJE_SIN_SEDES]})
    return sedes.sede_asignable(identificador_sede)


def _fin(plan: Plan, inicio: date) -> date:
    """El fin lo pone siempre la duración del plan: nadie lo elige."""
    return fechas.fin_por_defecto(inicio, plan.duracion, plan.unidad_duracion)


def _membresia(socio: Socio, plan: Plan, inicio: date, fin: date, tipo, cuenta) -> Membresia:
    return Membresia.objects.create(
        socio_id=socio.pk, sede_id=socio.sede_id, plan_id=plan.pk, plan_nombre=plan.nombre,
        duracion=plan.duracion, unidad_duracion=plan.unidad_duracion, precio=plan.precio,
        fecha_inicio=inicio, fecha_fin=fin, tipo=tipo,
        registrada_por=cuenta.codigo, registrada_por_nombre=cuenta.nombre_completo,
    )


def _periodo(plan_nombre: str, inicio: date, fin: date) -> str:
    return f"{plan_nombre} del {fechas.texto(inicio)} al {fechas.texto(fin)}"


def _recortar(texto: str) -> str:
    return texto if len(texto) <= LARGO_VALOR_BITACORA else texto[: LARGO_VALOR_BITACORA - 1] + "…"


def _validar_unicos(dni=None, correo=None, excluir=None, cuenta=None, hoy=None):
    """
    El DNI y el correo no se repiten. En el alta (sin excluir), si el dato es de un socio vencido que la cuenta puede
    gestionar, se ofrece renovar su membresía.
    """
    socios = Socio.objects.all()
    if excluir is not None:
        socios = socios.exclude(pk=excluir.pk)
    for campo, valor, nombre in (("dni", dni, "DNI"), ("correo", correo, "correo")):
        if not valor:
            continue
        existente = socios.filter(**{campo: valor}).first()
        if existente is None:
            continue
        alcance = _sede_de_alcance(cuenta) if cuenta is not None else None
        puede_gestionarlo = alcance is None or existente.sede_id == alcance
        if excluir is None and existente.fecha_fin < hoy and puede_gestionarlo:
            raise SocioRenovable(
                campo,
                f"Este {nombre} es de {existente.nombre_completo}, cuya membresía venció el "
                f"{fechas.texto(existente.fecha_fin)}.",
                existente,
            )
        if not puede_gestionarlo:
            raise DatoDuplicado(campo, f"Este {nombre} ya está registrado en otra sede.")
        raise DatoDuplicado(campo, f"Este {nombre} ya está registrado.")


# Consulta
def contexto(socios, hoy=None) -> dict[str, Any]:
    """Lo que necesita el serializer: hoy, días de aviso y las sedes y planes de las filas (una consulta por tipo)."""
    socios = list(socios)
    sedes_ids = {socio.sede_id for socio in socios}
    planes_ids = {socio.plan_id for socio in socios}
    return {
        "hoy": hoy or fechas.hoy(),
        "dias_aviso": dias_aviso(),
        "dias_inactividad": dias_inactividad(),
        "sedes": {sede.pk: sede for sede in Sede.objects.filter(pk__in=sedes_ids)} if sedes_ids else {},
        "planes": {plan.pk: plan for plan in Plan.objects.filter(pk__in=planes_ids)} if planes_ids else {},
        "cuentas_app": cuenta_app.estados_de(socios),
    }


def sede_de_consulta(cuenta, identificador_sede):
    """
    Id de la sede cuyos números se piden. De sede: siempre la suya. General: la elegida o, sin elegir, None (todas).
    """
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None or not identificador_sede:
        return sede_id
    codigo = extraer_codigo(identificador_sede)
    sede = Sede.objects.filter(codigo=codigo, eliminada=False).first() if codigo else None
    if sede is None:
        raise RecursoNoEncontrado("La sede no existe.")
    return sede.pk


def sedes_de_consulta(cuenta, identificadores) -> list | None:
    """Sedes de una lista filtrada. De sede: siempre la suya. General: las elegidas o, sin elegir, None (todas)."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None:
        return [sede_id]
    return sedes.ids_de(identificadores) if identificadores else None


def consultar(cuenta, filtros: dict[str, Any]) -> dict[str, Any]:
    """Página de socios con filtros (en cada uno vale cualquiera de los elegidos), los más recientes primero."""
    hoy = fechas.hoy()
    socios = _de_alcance(cuenta)
    sedes_ids = sedes_de_consulta(cuenta, filtros.get("sede", []))
    if sedes_ids is not None:
        socios = socios.filter(sede_id__in=sedes_ids)
    if filtros.get("plan"):
        codigos = [codigo for codigo in map(extraer_codigo, filtros["plan"]) if codigo]
        socios = socios.filter(plan_id__in=list(Plan.objects.filter(codigo__in=codigos).values_list("id", flat=True)))
    if filtros.get("estado"):
        aviso = dias_aviso()
        condiciones = (estados.filtro(estado, hoy, aviso) for estado in filtros["estado"])
        socios = socios.filter(reduce(operator.or_, condiciones))
    if filtros.get("asistencia") == "sin_asistir":
        socios = socios.filter(estados.filtro_sin_asistir(hoy, dias_inactividad()))
    if filtros.get("alta_desde"):
        socios = socios.filter(fecha_creacion__gte=fechas.inicio_del_dia(filtros["alta_desde"]))
    if filtros.get("alta_hasta"):
        socios = socios.filter(fecha_creacion__lt=fechas.inicio_del_dia(filtros["alta_hasta"] + timedelta(days=1)))
    for palabra in filtros.get("busqueda", "").split():
        socios = socios.filter(
            Q(nombres__icontains=palabra) | Q(apellidos__icontains=palabra) | Q(dni__icontains=palabra)
            | Q(correo__icontains=palabra)
        )

    total = socios.count()
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    paginas = max(1, math.ceil(total / por_pagina))
    pagina = min(filtros.get("pagina", 1), paginas)
    inicio = (pagina - 1) * por_pagina
    resultados = list(socios.order_by("-fecha_creacion")[inicio: inicio + por_pagina])
    return {"resultados": resultados, "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
            "desde": inicio + 1 if total else 0, "hasta": inicio + len(resultados)}


def obtener(identificador, cuenta) -> Socio:
    return _obtener(identificador, cuenta)


def membresias_de(socio: Socio) -> list[Membresia]:
    return list(Membresia.objects.filter(socio_id=socio.pk).order_by("-fecha_inicio", "-fecha_registro"))


def inicio_renovacion(socio: Socio, hoy=None) -> date:
    """Una renovación empieza al día siguiente del fin actual; si ya venció, hoy."""
    hoy = hoy or fechas.hoy()
    return max(hoy, socio.fecha_fin + timedelta(days=1))


# Alta (HU-057)
def crear(datos: dict[str, Any], cuenta) -> Socio:
    hoy = fechas.hoy()
    sede = _resolver_sede(cuenta, datos.get("sede"))
    _validar_unicos(dni=datos["dni"], correo=datos["correo"], cuenta=cuenta, hoy=hoy)
    plan = planes.plan_asignable(datos["plan"])
    inicio = hoy  # la membresía empieza el día en que se registra al socio (fecha del sistema)
    fin = _fin(plan, inicio)

    socio = Socio(
        **{campo: datos[campo] for campo in CAMPOS_DATOS if campo in datos},
        sede_id=sede.pk, plan_id=plan.pk, plan_nombre=plan.nombre, fecha_inicio=inicio, fecha_fin=fin,
    )
    socio.full_clean()
    socio.save()
    try:
        _membresia(socio, plan, inicio, fin, TipoMembresia.ALTA, cuenta)
        bitacora.registrar(TipoEvento.ALTA_SOCIO, cuenta, socio.codigo, "", _periodo(plan.nombre, inicio, fin))
        # El back de Usuario le envía el correo con el código para activar su cuenta
        cuenta_app.solicitar_codigo(socio, MotivoSolicitud.ALTA, cuenta)
    except Exception:
        # Sin transacciones: no queda un socio sin su membresía ni sin registro en la bitácora (RNF-10)
        SolicitudCodigoSocio.objects.filter(socio_id=socio.pk).delete()
        Membresia.objects.filter(socio_id=socio.pk).delete()
        Socio.objects.filter(pk=socio.pk).delete()
        registro.exception("No se pudo completar el alta del socio %s; se deshizo", socio.codigo)
        raise
    registro.info("Alta del socio %s en la sede %s (por %s)", socio.codigo, sede.codigo, cuenta.codigo)
    return socio


# Edición de datos
CAMPOS_EDITABLES = ("correo", "telefono")


def editar(identificador, datos: dict[str, Any], cuenta) -> Socio:
    """
    Solo el correo y el teléfono: nombres, apellidos, DNI y sede quedan como se registraron. El socio entra con el
    correo que figura aquí (el back de Usuario lo lee de "socios"). Al cambiarlo debe activar su cuenta de nuevo: se le
    envía un código al correo nuevo y, si ya la había activado, su contraseña y sus sesiones dejan de servir.
    Si su cuenta está desactivada, el código se envía al reactivarla.
    """
    socio = _obtener(identificador, cuenta)
    anteriores = {campo: getattr(socio, campo) for campo in CAMPOS_EDITABLES}
    _validar_unicos(correo=datos.get("correo") if datos.get("correo") != socio.correo else None,
                    excluir=socio, cuenta=cuenta)
    for campo in CAMPOS_EDITABLES:
        if campo in datos:
            setattr(socio, campo, datos[campo])

    cambiados = [campo for campo in anteriores if getattr(socio, campo) != anteriores[campo]]
    if not cambiados:
        return socio
    socio.fecha_actualizacion = timezone.now()
    socio.full_clean()
    socio.save()
    # Con el correo nuevo ya guardado, la cuenta (activa o no) queda sin código vigente para ese correo
    enviar = "correo" in cambiados and socio.activo and _necesita_codigo(socio)
    solicitud = None
    try:
        nombres = ", ".join(NOMBRES_CAMPOS[campo] for campo in cambiados)
        antes = "; ".join(f"{NOMBRES_CAMPOS[campo]}: {anteriores[campo] or '—'}" for campo in cambiados)
        bitacora.registrar(TipoEvento.CAMBIO_DATOS_SOCIO, cuenta, socio.codigo, _recortar(antes),
                           f"Cambió: {nombres}")
        if enviar:
            solicitud = cuenta_app.solicitar_codigo(socio, MotivoSolicitud.REENVIO, cuenta)
            bitacora.registrar(TipoEvento.ENVIO_CODIGO_SOCIO, cuenta, socio.codigo, "", socio.correo)
    except Exception:
        Socio.objects.filter(pk=socio.pk).update(**anteriores)
        if solicitud:
            SolicitudCodigoSocio.objects.filter(pk=solicitud.pk).delete()
        registro.exception("No se pudo registrar en la bitácora el cambio del socio %s; se deshizo", socio.codigo)
        raise
    return socio


# Renovación de la membresía
def renovar(identificador, datos: dict[str, Any], cuenta) -> Socio:
    """
    Registra una nueva membresía. El inicio no se elige: al día siguiente del fin de la actual (sin superponerse) o,
    si ya venció, hoy. Si es continua, el socio no pierde ni un día de acceso.
    """
    socio = _obtener(identificador, cuenta)
    if not socio.activo:
        raise OperacionNoPermitida("La cuenta del socio está desactivada. Reactívala antes de renovar su membresía.")
    hoy = fechas.hoy()
    plan = planes.plan_asignable(datos["plan"])
    inicio = inicio_renovacion(socio, hoy)
    fin = _fin(plan, inicio)

    anteriores = {campo: getattr(socio, campo) for campo in ("plan_id", "plan_nombre", "fecha_inicio", "fecha_fin")}
    continua = inicio == socio.fecha_fin + timedelta(days=1)
    socio.plan_id, socio.plan_nombre, socio.fecha_fin = plan.pk, plan.nombre, fin
    if not continua:
        socio.fecha_inicio = inicio
    socio.fecha_actualizacion = timezone.now()
    socio.save()
    membresia = None
    try:
        membresia = _membresia(socio, plan, inicio, fin, TipoMembresia.RENOVACION, cuenta)
        bitacora.registrar(
            TipoEvento.RENOVACION_MEMBRESIA, cuenta, socio.codigo,
            _periodo(anteriores["plan_nombre"], anteriores["fecha_inicio"], anteriores["fecha_fin"]),
            _periodo(plan.nombre, inicio, fin),
        )
    except Exception:
        if membresia is not None:
            Membresia.objects.filter(pk=membresia.pk).delete()
        Socio.objects.filter(pk=socio.pk).update(**anteriores)
        registro.exception("No se pudo completar la renovación del socio %s; se deshizo", socio.codigo)
        raise
    registro.info("Renovación del socio %s hasta %s (por %s)", socio.codigo, fin, cuenta.codigo)
    return socio


def _necesita_codigo(socio) -> bool:
    """Su cuenta no está activa con el correo actual y no hay ningún envío en curso."""
    estado = cuenta_app.estado_de(socio)["estado"]
    return estado not in (cuenta_app.EstadoCuenta.ACTIVA, cuenta_app.EstadoCuenta.ENVIANDO)


# Activar y desactivar la cuenta
def cambiar_estado(identificador, activo: bool, cuenta) -> Socio:
    """
    Desactivada, el socio no puede entrar a PikaFit (web ni app); su historial y su membresía se conservan. Al
    reactivarla, si ya había activado su cuenta vuelve a entrar con su correo y su contraseña; si no (o si mientras
    tanto se le cambió el correo), se le envía un código nuevo.
    """
    socio = _obtener(identificador, cuenta)
    if socio.activo == activo:
        return socio
    # Al reactivar, si su cuenta no está activa con el correo actual, se le envía un código nuevo
    enviar = activo and _necesita_codigo(socio)
    socio.activo = activo
    socio.fecha_actualizacion = timezone.now()
    socio.save(update_fields=["activo", "fecha_actualizacion"])
    solicitud = None
    try:
        tipo = TipoEvento.REACTIVACION_SOCIO if activo else TipoEvento.DESACTIVACION_SOCIO
        anterior, nuevo = ("inactivo", "activo") if activo else ("activo", "inactivo")
        bitacora.registrar(tipo, cuenta, socio.codigo, anterior, nuevo)
        if enviar:
            solicitud = cuenta_app.solicitar_codigo(socio, MotivoSolicitud.REENVIO, cuenta)
            bitacora.registrar(TipoEvento.ENVIO_CODIGO_SOCIO, cuenta, socio.codigo, "", socio.correo)
    except Exception:
        Socio.objects.filter(pk=socio.pk).update(activo=not activo)
        if solicitud:
            SolicitudCodigoSocio.objects.filter(pk=solicitud.pk).delete()
        raise
    return socio


# Para Sedes: una sede con socios no se elimina
# Código de activación de la cuenta
def reenviar_codigo(identificador, cuenta) -> Socio:
    """
    Pide un código nuevo para activar la cuenta (por ejemplo, porque venció). Lo usa el administrador cuando el socio
    se acerca a su sede. No aplica si ya activó su cuenta, si está desactivado o si ya hay un envío en curso.
    """
    socio = _obtener(identificador, cuenta)
    if not socio.activo:
        raise OperacionNoPermitida("La cuenta del socio está desactivada. Reactívala antes de enviarle un código.")
    estado = cuenta_app.estado_de(socio)["estado"]
    if estado == cuenta_app.EstadoCuenta.ACTIVA:
        raise OperacionNoPermitida("El socio ya activó su cuenta.")
    if estado == cuenta_app.EstadoCuenta.ENVIANDO:
        raise OperacionNoPermitida("Ya estamos enviando un código a este socio. Espera unos segundos.")
    solicitud = cuenta_app.solicitar_codigo(socio, MotivoSolicitud.REENVIO, cuenta)
    try:
        bitacora.registrar(TipoEvento.ENVIO_CODIGO_SOCIO, cuenta, socio.codigo, "", socio.correo)
    except Exception:
        SolicitudCodigoSocio.objects.filter(pk=solicitud.pk).delete()
        registro.exception("No se pudo registrar en la bitácora el envío de código al socio %s; se deshizo",
                           socio.codigo)
        raise
    registro.info("Código de activación pedido para el socio %s (por %s)", socio.codigo, cuenta.codigo)
    return socio


def socios_en_sede(sede) -> int:
    return Socio.objects.filter(sede_id=sede.pk).count()
