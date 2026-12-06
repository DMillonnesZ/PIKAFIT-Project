"""
Reglas de las sedes del gimnasio (HU-010) y del alcance por sede (HU-006).

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- Siempre hay una sola sede principal (la primera que se crea lo es): es la del gerente general. También puede tener
  jefes de sede, que solo ven lo de esa sede.
- La principal no se desactiva ni se elimina; para cambiarla se marca otra como principal.
- Una sede con jefes asignados no se desactiva ni se elimina: primero se los reasigna.
- Eliminar solo quita de la lista una sede registrada por error (sin socios): el documento y su historial se conservan.
"""
import logging
from typing import Any

from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import DatoDuplicado, OperacionNoPermitida, RecursoNoEncontrado, SinPermiso
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from cuenta.persistencia.models import Administrador

from sedes.persistencia import archivos
from sedes.dominio import ubigeo
from sedes.persistencia.models import Sede

registro = logging.getLogger("sedes")

CAMPOS_DATOS = (
    "nombre", "descripcion", "direccion", "departamento", "provincia", "distrito", "latitud", "longitud",
    "telefono", "telefono_secundario", "correo", "hora_apertura", "hora_cierre",
)
NOMBRES_CAMPOS = {
    "nombre": "nombre", "descripcion": "descripción", "direccion": "dirección", "departamento": "departamento",
    "provincia": "provincia", "distrito": "distrito", "latitud": "ubicación", "longitud": "ubicación",
    "telefono": "teléfono", "telefono_secundario": "teléfono secundario", "correo": "correo",
    "hora_apertura": "horario", "hora_cierre": "horario",
}


# Utilidades internas
def _vigentes():
    return Sede.objects.filter(eliminada=False)


def _obtener(identificador) -> Sede:
    codigo = extraer_codigo(identificador)
    sede = _vigentes().filter(codigo=codigo).first() if codigo else None
    if sede is None:
        raise RecursoNoEncontrado("La sede no existe.")
    return sede


def _validar_nombre_unico(nombre, excluir=None):
    sedes = _vigentes().filter(nombre__iexact=nombre.strip())
    if excluir is not None:
        sedes = sedes.exclude(pk=excluir.pk)
    if sedes.exists():
        raise DatoDuplicado("nombre", "Ya existe una sede con este nombre.")


def _administradores(sede) -> int:
    return Administrador.objects.filter(sede_id=sede.pk, eliminado=False).count()


def _registrar(tipo, cuenta, sede, anterior, nuevo):
    bitacora.registrar(tipo, cuenta, sede.codigo, anterior, nuevo)


# Consulta (cada administrador ve lo que su alcance permite)
def listar(cuenta) -> list[Sede]:
    """General: todas (la principal primero). De sede: solo la suya."""
    if es_general(cuenta):
        return sorted(_vigentes(), key=lambda sede: (not sede.principal, sede.nombre.lower()))
    return list(_vigentes().filter(pk=cuenta.sede_id))


def obtener(identificador, cuenta) -> Sede:
    sede = _obtener(identificador)
    if not es_general(cuenta) and sede.pk != cuenta.sede_id:
        raise SinPermiso()
    return sede


def administradores_por_sede(sedes) -> dict[Any, list[dict[str, str]]]:
    """
    Administradores de cada sede (para mostrarlos en la tarjeta), en una sola consulta. El gerente general va en la
    principal: es su sede aunque no la tenga guardada.
    """
    claves = [sede.pk for sede in sedes]
    principal = next((sede.pk for sede in sedes if sede.principal), None)
    resultado: dict[Any, list[dict[str, str]]] = {clave: [] for clave in claves}
    cuentas = Administrador.objects.filter(Q(sede_id__in=claves) | Q(gerente_general=True), eliminado=False)
    for cuenta in cuentas.order_by("apellidos", "nombres"):
        clave = principal if cuenta.gerente_general else cuenta.sede_id
        if clave in resultado:
            resultado[clave].append({"identificador": cuenta.identificador, "nombre": cuenta.nombre_completo})
    return resultado


# Alta
def _ubigeo_oficial(sede: Sede) -> None:
    """Deja departamento, provincia y distrito con su nombre oficial o lanza error bajo el campo que no corresponde."""
    ubigeo.aplicar(sede)


def crear(datos: dict[str, Any], cuenta) -> Sede:
    _validar_nombre_unico(datos["nombre"])
    primera = not _vigentes().exists()  # la primera sede siempre es la principal
    sede = Sede(**{campo: datos[campo] for campo in CAMPOS_DATOS if campo in datos}, principal=primera)
    _ubigeo_oficial(sede)
    sede.full_clean()
    sede.save()
    try:
        _registrar(TipoEvento.ALTA_SEDE, cuenta, sede, "", sede.nombre)
    except Exception:
        Sede.objects.filter(pk=sede.pk).delete()  # sin transacciones: no queda una sede sin registro (RNF-10)
        registro.exception("No se pudo registrar en la bitácora el alta de la sede %s; se deshizo", sede.codigo)
        raise
    registro.info("Alta de sede %s (por %s)", sede.codigo, cuenta.codigo)
    return sede


# Edición de datos
def editar(identificador, datos: dict[str, Any], cuenta) -> Sede:
    sede = _obtener(identificador)
    if "nombre" in datos and datos["nombre"].strip().lower() != sede.nombre.lower():
        _validar_nombre_unico(datos["nombre"], excluir=sede)
    anteriores = {campo: getattr(sede, campo) for campo in CAMPOS_DATOS}
    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(sede, campo, datos[campo])
    # Con lo enviado y lo ya guardado: el horario y que el distrito sea de la provincia y esta del departamento
    try:
        if sede.hora_apertura >= sede.hora_cierre:
            raise ValidationError({"hora_cierre": ["La hora de cierre debe ser después de la apertura."]})
        _ubigeo_oficial(sede)
    except ValidationError:
        for campo, valor in anteriores.items():
            setattr(sede, campo, valor)
        raise
    cambiados = [campo for campo in CAMPOS_DATOS if getattr(sede, campo) != anteriores[campo]]
    if not cambiados:
        return sede

    sede.fecha_actualizacion = timezone.now()
    sede.full_clean()
    sede.save()
    try:
        nombres = ", ".join(dict.fromkeys(NOMBRES_CAMPOS[campo] for campo in cambiados))
        _registrar(TipoEvento.CAMBIO_DATOS_SEDE, cuenta, sede, anteriores["nombre"], f"Cambió: {nombres}")
    except Exception:
        Sede.objects.filter(pk=sede.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio de la sede %s; se deshizo", sede.codigo)
        raise
    return sede


# Estado
def cambiar_estado(identificador, activa: bool, cuenta) -> Sede:
    """Una sede inactiva no se ofrece para socios ni máquinas nuevas; su historial se conserva."""
    sede = _obtener(identificador)
    if sede.activa == activa:
        return sede
    if not activa:
        if sede.principal:
            raise OperacionNoPermitida("La sede principal no se puede desactivar. Primero marca otra como principal.")
        asignados = _administradores(sede)
        if asignados:
            raise OperacionNoPermitida(
                f"La sede tiene {asignados} jefe(s) de sede asignado(s). Asígnalos a otra sede en Personal antes "
                "de desactivarla."
            )
    sede.activa = activa
    sede.fecha_actualizacion = timezone.now()
    sede.save(update_fields=["activa", "fecha_actualizacion"])
    try:
        tipo = TipoEvento.REACTIVACION_SEDE if activa else TipoEvento.DESACTIVACION_SEDE
        anterior, nuevo = ("inactiva", "activa") if activa else ("activa", "inactiva")
        _registrar(tipo, cuenta, sede, anterior, nuevo)
    except Exception:
        Sede.objects.filter(pk=sede.pk).update(activa=not activa)
        raise
    return sede


# Sede principal
def establecer_principal(identificador, cuenta) -> Sede:
    """
    Marca la sede como principal y quita la marca a la anterior. Pasa a ser la sede del gerente general; los jefes de
    sede de ambas siguen en la suya con los mismos permisos.
    """
    sede = _obtener(identificador)
    if sede.principal:
        return sede
    if not sede.activa:
        raise OperacionNoPermitida("Activa la sede antes de marcarla como principal.")
    anterior = _vigentes().filter(principal=True).first()
    sede.principal = True
    sede.fecha_actualizacion = timezone.now()
    sede.save(update_fields=["principal", "fecha_actualizacion"])
    _vigentes().filter(principal=True).exclude(pk=sede.pk).update(principal=False)
    try:
        _registrar(TipoEvento.CAMBIO_SEDE_PRINCIPAL, cuenta, sede, anterior.nombre if anterior else "", sede.nombre)
    except Exception:
        Sede.objects.filter(pk=sede.pk).update(principal=False)
        if anterior is not None:
            Sede.objects.filter(pk=anterior.pk).update(principal=True)
        raise
    registro.info("Sede principal: %s (por %s)", sede.codigo, cuenta.codigo)
    return sede


# Eliminar
def eliminar(identificador, cuenta) -> None:
    """
    Para una sede registrada por error. Se rechaza si es la principal, tiene administradores asignados o socios
    inscritos (HU-057) o máquinas registradas (HU-015): en ese caso se desactiva.
    """
    from maquinas.aplicacion.services import maquinas_en_sede  # imports tardíos: socios y máquinas usan sedes
    from socios.aplicacion.services import socios_en_sede

    sede = _obtener(identificador)
    if sede.principal:
        raise OperacionNoPermitida("La sede principal no se puede eliminar.")
    asignados = _administradores(sede)
    if asignados:
        raise OperacionNoPermitida(
            f"La sede tiene {asignados} jefe(s) de sede asignado(s). Asígnalos a otra sede en Personal antes de "
            "eliminarla."
        )
    inscritos = socios_en_sede(sede)
    if inscritos:
        raise OperacionNoPermitida(
            f"La sede tiene {inscritos} socio(s) inscrito(s). Desactívala para que no reciba socios nuevos; "
            "su historial se conserva."
        )
    registradas = maquinas_en_sede(sede)
    if registradas:
        raise OperacionNoPermitida(
            f"La sede tiene {registradas} máquina(s) registrada(s). Desactívala para que no reciba máquinas nuevas; "
            "su historial se conserva."
        )
    foto = sede.foto
    sede.eliminada = True
    sede.activa = False
    sede.foto = ""
    sede.fecha_eliminacion = timezone.now()
    sede.save(update_fields=["eliminada", "activa", "foto", "fecha_eliminacion"])
    try:
        _registrar(TipoEvento.ELIMINACION_SEDE, cuenta, sede, sede.nombre, "eliminada")
    except Exception:
        Sede.objects.filter(pk=sede.pk).update(eliminada=False, activa=True, foto=foto, fecha_eliminacion=None)
        raise
    archivos.borrar_foto(foto)
    registro.info("Sede %s eliminada de la lista (por %s)", sede.codigo, cuenta.codigo)


# Foto
def cambiar_foto(identificador, archivo, cuenta) -> Sede:
    sede = _obtener(identificador)
    anterior = sede.foto
    sede.foto = archivos.guardar_foto(archivo)
    sede.fecha_actualizacion = timezone.now()
    sede.save(update_fields=["foto", "fecha_actualizacion"])
    try:
        _registrar(TipoEvento.CAMBIO_FOTO_SEDE, cuenta, sede, "foto anterior" if anterior else "", "foto nueva")
    except Exception:
        archivos.borrar_foto(sede.foto)
        Sede.objects.filter(pk=sede.pk).update(foto=anterior)
        raise
    archivos.borrar_foto(anterior)
    return sede


def quitar_foto(identificador, cuenta) -> Sede:
    sede = _obtener(identificador)
    if not sede.foto:
        return sede
    anterior = sede.foto
    sede.foto = ""
    sede.save(update_fields=["foto"])
    _registrar(TipoEvento.CAMBIO_FOTO_SEDE, cuenta, sede, "foto anterior", "sin foto")
    archivos.borrar_foto(anterior)
    return sede


# Para Personal: sede que se asigna a un jefe de sede
def ids_de(identificadores) -> list:
    """_id de cada sede elegida en un filtro (eliminadas no); si alguna no existe, 404."""
    codigos = [extraer_codigo(identificador) for identificador in identificadores]
    encontradas = {sede.codigo: sede.pk for sede in _vigentes().filter(codigo__in=[c for c in codigos if c])}
    if len(encontradas) != len(set(codigos)) or None in codigos:
        raise RecursoNoEncontrado("La sede no existe.")
    return list(encontradas.values())


def sede_asignable(identificador) -> Sede:
    """Sede activa y vigente por su identificador; si no, error de datos bajo el campo sede."""
    codigo = extraer_codigo(identificador)
    sede = _vigentes().filter(codigo=codigo, activa=True).first() if codigo else None
    if sede is None:
        raise ValidationError({"sede": ["La sede no existe o está inactiva."]})
    return sede


def hay_sedes_activas() -> bool:
    return _vigentes().filter(activa=True).exists()
