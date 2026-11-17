"""
Socios y membresías (HU-057): alta con su membresía, edición, renovación y estado de la cuenta.

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- Alcance por sede (HU-006): la administración general ve y gestiona todos los socios; un administrador de sede,
  solo los de su sede, y los inscribe en ella.
- El DNI y el correo de Google no se repiten. Si pertenecen a un socio con la membresía vencida, en vez de crear otra
  cuenta se ofrece renovar la suya (respuesta 409 SOCIO_RENOVABLE con su identificador).
- Al guardar, la cuenta queda activa: el socio entra a la app con su DNI y su cuenta de Google (HU-002).
- Sin transacciones en MongoDB: si un paso falla se deshace lo anterior a mano.
"""
import logging
import math
from datetime import date, timedelta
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
# Límites razonables de las fechas de una membresía
DIAS_ATRAS_INICIO = 365
DIAS_ADELANTE_INICIO = 90
ANIOS_MAXIMOS = 5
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


def _fechas(plan: Plan, inicio: date, fin: date | None, hoy: date) -> tuple[date, date]:
    """Valida el periodo; sin fecha de fin, la calcula con la duración del plan."""
    if inicio < hoy - timedelta(days=DIAS_ATRAS_INICIO):
        raise ValidationError({"fecha_inicio": ["La fecha de inicio no puede ser de hace más de un año."]})
    if inicio > hoy + timedelta(days=DIAS_ADELANTE_INICIO):
        raise ValidationError({"fecha_inicio": [f"La fecha de inicio puede estar como máximo a {DIAS_ADELANTE_INICIO} "
                                                "días de hoy."]})
    fin = fin or fechas.fin_por_defecto(inicio, plan.duracion, plan.unidad_duracion)
    if fin < inicio:
        raise ValidationError({"fecha_fin": ["La fecha de fin debe ser igual o posterior a la de inicio."]})
    if fin < hoy:
        raise ValidationError({"fecha_fin": ["La fecha de fin ya pasó: la membresía nacería vencida."]})
    if fin > fechas.sumar_meses(inicio, ANIOS_MAXIMOS * 12):
        raise ValidationError({"fecha_fin": [f"Una membresía dura como máximo {ANIOS_MAXIMOS} años."]})
    return inicio, fin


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
        "cuentas_app": cuenta_app.estados_de(socio.pk for socio in socios),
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


def consultar(cuenta, filtros: dict[str, Any]) -> dict[str, Any]:
    """Página de socios con filtros, del alta más reciente a la más antigua."""
    hoy = fechas.hoy()
    socios = _de_alcance(cuenta)
    sede_id = sede_de_consulta(cuenta, filtros.get("sede"))
    if sede_id is not None:
        socios = socios.filter(sede_id=sede_id)
    if filtros.get("plan"):
        codigo = extraer_codigo(filtros["plan"])
        plan = Plan.objects.filter(codigo=codigo).first() if codigo else None
        socios = socios.filter(plan_id=plan.pk) if plan else socios.none()
    if filtros.get("estado"):
        socios = socios.filter(estados.filtro(filtros["estado"], hoy, dias_aviso()))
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
    inicio, fin = _fechas(plan, datos["fecha_inicio"], datos.get("fecha_fin"), hoy)

    socio = Socio(
        **{campo: datos[campo] for campo in CAMPOS_DATOS if campo in datos},
        sede_id=sede.pk, plan_id=plan.pk, plan_nombre=plan.nombre, fecha_inicio=inicio, fecha_fin=fin,
    )
    socio.full_clean()
    socio.save()
    try:
        _membresia(socio, plan, inicio, fin, TipoMembresia.ALTA, cuenta)
        bitacora.registrar(TipoEvento.ALTA_SOCIO, cuenta, socio.codigo, "", _periodo(plan.nombre, inicio, fin))
        # El back de Usuario le envía el correo con el código para activar su cuenta en la app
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
def editar(identificador, datos: dict[str, Any], cuenta) -> Socio:
    """Nombres, apellidos, DNI, correo, teléfono y, solo la administración general, la sede."""
    socio = _obtener(identificador, cuenta)
    anteriores = {campo: getattr(socio, campo) for campo in (*CAMPOS_DATOS, "sede_id")}
    _validar_unicos(
        dni=datos.get("dni") if datos.get("dni") != socio.dni else None,
        correo=datos.get("correo") if datos.get("correo") != socio.correo else None,
        excluir=socio, cuenta=cuenta,
    )
    if datos.get("sede"):
        if _sede_de_alcance(cuenta) is not None:
            if extraer_codigo(datos["sede"]) != Sede.objects.get(pk=socio.sede_id).codigo:
                raise SinPermiso("Solo la administración general cambia la sede de un socio.")
        else:
            sede = Sede.objects.filter(pk=socio.sede_id).first()
            if sede is None or extraer_codigo(datos["sede"]) != sede.codigo:
                socio.sede_id = sedes.sede_asignable(datos["sede"]).pk
    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(socio, campo, datos[campo])

    cambiados = [campo for campo in anteriores if getattr(socio, campo) != anteriores[campo]]
    if not cambiados:
        return socio
    socio.fecha_actualizacion = timezone.now()
    socio.full_clean()
    socio.save()
    try:
        nombres = ", ".join(NOMBRES_CAMPOS[campo] for campo in cambiados)
        antes = "; ".join(f"{NOMBRES_CAMPOS[campo]}: {anteriores[campo]}" for campo in cambiados if campo != "sede_id")
        bitacora.registrar(TipoEvento.CAMBIO_DATOS_SOCIO, cuenta, socio.codigo, _recortar(antes),
                           f"Cambió: {nombres}")
    except Exception:
        Socio.objects.filter(pk=socio.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio del socio %s; se deshizo", socio.codigo)
        raise
    return socio


# Renovación de la membresía
def renovar(identificador, datos: dict[str, Any], cuenta) -> Socio:
    """
    Registra una nueva membresía. Empieza después de la actual (sin superponerse); si no se indica, al día siguiente
    de su fin o, si ya venció, hoy. Si es continua, el socio no pierde ni un día de acceso.
    """
    socio = _obtener(identificador, cuenta)
    if not socio.activo:
        raise OperacionNoPermitida("La cuenta del socio está desactivada. Reactívala antes de renovar su membresía.")
    hoy = fechas.hoy()
    plan = planes.plan_asignable(datos["plan"])
    inicio = datos.get("fecha_inicio") or inicio_renovacion(socio, hoy)
    if inicio <= socio.fecha_fin:
        raise ValidationError({"fecha_inicio": [
            f"La membresía actual termina el {fechas.texto(socio.fecha_fin)}: la nueva debe empezar después."
        ]})
    inicio, fin = _fechas(plan, inicio, datos.get("fecha_fin"), hoy)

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


# Activar y desactivar la cuenta
def cambiar_estado(identificador, activo: bool, cuenta) -> Socio:
    """Desactivada, el socio no puede entrar a la app; su historial y su membresía se conservan."""
    socio = _obtener(identificador, cuenta)
    if socio.activo == activo:
        return socio
    socio.activo = activo
    socio.fecha_actualizacion = timezone.now()
    socio.save(update_fields=["activo", "fecha_actualizacion"])
    try:
        tipo = TipoEvento.REACTIVACION_SOCIO if activo else TipoEvento.DESACTIVACION_SOCIO
        anterior, nuevo = ("inactivo", "activo") if activo else ("activo", "inactivo")
        bitacora.registrar(tipo, cuenta, socio.codigo, anterior, nuevo)
    except Exception:
        Socio.objects.filter(pk=socio.pk).update(activo=not activo)
        raise
    return socio


# Para Sedes: una sede con socios no se elimina
# Código de activación de la app
def reenviar_codigo(identificador, cuenta) -> Socio:
    """
    Pide un código nuevo para activar la app (por ejemplo, porque venció). Lo usa el administrador cuando el socio
    se acerca a su sede. No aplica si ya activó su cuenta, si está desactivado o si ya hay un envío en curso.
    """
    socio = _obtener(identificador, cuenta)
    if not socio.activo:
        raise OperacionNoPermitida("La cuenta del socio está desactivada. Reactívala antes de enviarle un código.")
    estado = cuenta_app.estado_de(socio.pk)["estado"]
    if estado == cuenta_app.EstadoCuenta.ACTIVA:
        raise OperacionNoPermitida("El socio ya activó su cuenta en la app.")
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
