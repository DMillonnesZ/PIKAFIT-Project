"""
Reglas de las clínicas afiliadas (HU-010).

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- Las clínicas son de toda la empresa: todo el personal del gimnasio las ve; solo la gerencia general las registra,
  modifica su afiliación (nombre, RUC, ubicación, foto) y les asigna su jefe en Personal. El contacto, el horario y
  la guía los registra la gerencia al afiliarla y luego los mantiene la propia clínica (mi_clinica).
- El RUC no se repite entre clínicas vigentes.
- Desactivar una clínica deja a su personal sin acceso al panel hasta que se reactive (se cierran sus sesiones).
- Eliminar solo quita de la lista una clínica registrada por error, sin personal: el documento y su historial se
  conservan.
"""
import logging
from typing import Any

from django.utils import timezone

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from core.excepciones import DatoDuplicado, OperacionNoPermitida, RecursoNoEncontrado
from core.identificadores import extraer_codigo
from cuenta.dominio.roles import Rol
from cuenta.persistencia.models import Administrador
from sedes.persistencia import archivos
from sedes.dominio import ubigeo

from clinicas.dominio.constantes import CARPETA_FOTOS
from clinicas.persistencia.models import Clinica

registro = logging.getLogger("clinicas")

CAMPOS_DATOS = (
    "nombre", "ruc", "descripcion", "direccion", "departamento", "provincia", "distrito", "latitud", "longitud",
    "telefono", "correo", "horario", "requisitos",
)
NOMBRES_CAMPOS = {
    "nombre": "nombre", "ruc": "RUC", "descripcion": "descripción", "direccion": "dirección",
    "departamento": "ubicación", "provincia": "ubicación", "distrito": "ubicación", "latitud": "ubicación",
    "longitud": "ubicación", "telefono": "teléfono", "correo": "correo", "horario": "horario", "requisitos": "guía",
}
LIMITE_HISTORIAL = 30
TEXTOS_HISTORIAL = {
    TipoEvento.ALTA_CLINICA: lambda r: "Registró la clínica",
    TipoEvento.CAMBIO_DATOS_CLINICA: lambda r: r.valor_nuevo.replace("Cambió:", "Actualizó") or "Actualizó la clínica",
    TipoEvento.CAMBIO_FOTO_CLINICA: lambda r: "Quitó la foto" if r.valor_nuevo == "sin foto" else "Cambió la foto",
    TipoEvento.DESACTIVACION_CLINICA: lambda r: "Desactivó la clínica",
    TipoEvento.REACTIVACION_CLINICA: lambda r: "Reactivó la clínica",
}


# Utilidades internas
def _vigentes():
    return Clinica.objects.filter(eliminada=False)


def _obtener(identificador) -> Clinica:
    codigo = extraer_codigo(identificador)
    clinica = _vigentes().filter(codigo=codigo).first() if codigo else None
    if clinica is None:
        raise RecursoNoEncontrado("La clínica no existe.")
    return clinica


def _validar_ruc_unico(ruc, excluir=None):
    clinicas = _vigentes().filter(ruc=ruc)
    if excluir is not None:
        clinicas = clinicas.exclude(pk=excluir.pk)
    if clinicas.exists():
        raise DatoDuplicado("ruc", "Ya hay una clínica registrada con este RUC.")


def _personal(clinica):
    return Administrador.objects.filter(clinica_id=clinica.pk, eliminado=False)


def _rechazar_si_tiene_personal(clinica):
    """Solo se elimina una clínica sin personal: con jefe, primero se lo elimina; con recepcionistas, se desactiva."""
    if _personal(clinica).filter(rol=Rol.ADMINISTRADOR_CLINICA).exists():
        raise OperacionNoPermitida("La clínica tiene un jefe de clínica. Elimínalo en Personal antes de eliminarla.")
    if _personal(clinica).exists():
        raise OperacionNoPermitida(
            "La clínica ya registró a sus recepcionistas, así que no se puede eliminar. Desactívala si dejó de estar "
            "afiliada."
        )


def _cerrar_sesiones_del_personal(clinica):
    """Al desactivar la clínica: su personal no puede seguir en el panel con las sesiones que ya tenía abiertas."""
    for cuenta in _personal(clinica):
        cuenta.version_sesion += 1  # invalida los tokens ya emitidos
        cuenta.save(update_fields=["version_sesion"])


def _registrar(tipo, cuenta, clinica, anterior, nuevo):
    bitacora.registrar(tipo, cuenta, clinica.codigo, anterior, nuevo)


# Consulta
def listar() -> list[Clinica]:
    """Todas las vigentes (activas e inactivas) por nombre."""
    return sorted(_vigentes(), key=lambda clinica: clinica.nombre.lower())


def obtener(identificador) -> Clinica:
    return _obtener(identificador)


def personal_por_clinica(clinicas) -> dict[Any, dict[str, Any]]:
    """
    Jefes de cada clínica y cuántos recepcionistas tiene (para la pestaña Personal del detalle), en una sola consulta.
    De los recepcionistas solo va el número: los gestiona la propia clínica.
    """
    claves = [clinica.pk for clinica in clinicas]
    resultado: dict[Any, dict[str, Any]] = {clave: {"jefes": [], "recepcionistas": 0} for clave in claves}
    cuentas = Administrador.objects.filter(clinica_id__in=claves, eliminado=False).order_by("apellidos", "nombres")
    for cuenta in cuentas:
        if cuenta.rol != Rol.ADMINISTRADOR_CLINICA:
            resultado[cuenta.clinica_id]["recepcionistas"] += 1
            continue
        resultado[cuenta.clinica_id]["jefes"].append({
            "identificador": cuenta.identificador,
            "nombre": cuenta.nombre_completo,
            "estado": cuenta.estado,
        })
    return resultado


def historial(identificador) -> list[dict[str, Any]]:
    """Cambios de la clínica en la bitácora, del más nuevo al más antiguo."""
    clinica = _obtener(identificador)
    registros = RegistroBitacora.objects.filter(
        afectado=clinica.codigo, tipo__in=list(TEXTOS_HISTORIAL)
    ).order_by("-fecha")[:LIMITE_HISTORIAL]
    return [
        {"fecha": r.fecha, "responsable": r.realizado_por_nombre, "accion": TEXTOS_HISTORIAL[TipoEvento(r.tipo)](r)}
        for r in registros
    ]


# Alta
def crear(datos: dict[str, Any], cuenta) -> Clinica:
    _validar_ruc_unico(datos["ruc"])
    clinica = Clinica(**{campo: datos[campo] for campo in CAMPOS_DATOS if campo in datos})
    ubigeo.aplicar(clinica)
    clinica.full_clean()
    clinica.save()
    try:
        _registrar(TipoEvento.ALTA_CLINICA, cuenta, clinica, "", clinica.nombre)
    except Exception:
        Clinica.objects.filter(pk=clinica.pk).delete()  # sin transacciones: no queda una clínica sin registro
        registro.exception("No se pudo registrar en la bitácora el alta de la clínica %s; se deshizo", clinica.codigo)
        raise
    registro.info("Alta de clínica %s (por %s)", clinica.codigo, cuenta.codigo)
    return clinica


# Edición (datos, horario y guía)
def editar(identificador, datos: dict[str, Any], cuenta) -> Clinica:
    clinica = _obtener(identificador)
    if "ruc" in datos and datos["ruc"] != clinica.ruc:
        _validar_ruc_unico(datos["ruc"], excluir=clinica)
    anteriores = {campo: getattr(clinica, campo) for campo in CAMPOS_DATOS}
    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(clinica, campo, datos[campo])
    try:
        ubigeo.aplicar(clinica)  # con lo enviado y lo ya guardado
    except Exception:
        for campo, valor in anteriores.items():
            setattr(clinica, campo, valor)
        raise
    cambiados = [campo for campo in CAMPOS_DATOS if getattr(clinica, campo) != anteriores[campo]]
    if not cambiados:
        return clinica

    clinica.fecha_actualizacion = timezone.now()
    clinica.full_clean()
    clinica.save()
    try:
        nombres = ", ".join(dict.fromkeys(NOMBRES_CAMPOS[campo] for campo in cambiados))
        _registrar(TipoEvento.CAMBIO_DATOS_CLINICA, cuenta, clinica, anteriores["nombre"], f"Cambió: {nombres}")
    except Exception:
        Clinica.objects.filter(pk=clinica.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio de la clínica %s; se deshizo",
                           clinica.codigo)
        raise
    return clinica


# Estado
def cambiar_estado(identificador, activa: bool, cuenta) -> Clinica:
    """
    Una clínica inactiva no se muestra a los socios, no se asigna a personal nuevo y su personal no entra al panel;
    su historial se conserva.
    """
    clinica = _obtener(identificador)
    if clinica.activa == activa:
        return clinica
    clinica.activa = activa
    clinica.fecha_actualizacion = timezone.now()
    clinica.save(update_fields=["activa", "fecha_actualizacion"])
    try:
        tipo = TipoEvento.REACTIVACION_CLINICA if activa else TipoEvento.DESACTIVACION_CLINICA
        anterior, nuevo = ("inactiva", "activa") if activa else ("activa", "inactiva")
        _registrar(tipo, cuenta, clinica, anterior, nuevo)
    except Exception:
        Clinica.objects.filter(pk=clinica.pk).update(activa=not activa)
        raise
    if not activa:
        _cerrar_sesiones_del_personal(clinica)
    return clinica


# Eliminar
def eliminar(identificador, cuenta) -> None:
    """Para una clínica registrada por error. Se rechaza si tiene personal asignado."""
    clinica = _obtener(identificador)
    _rechazar_si_tiene_personal(clinica)
    foto = clinica.foto
    clinica.eliminada = True
    clinica.activa = False
    clinica.foto = ""
    clinica.fecha_eliminacion = timezone.now()
    clinica.save(update_fields=["eliminada", "activa", "foto", "fecha_eliminacion"])
    try:
        _registrar(TipoEvento.ELIMINACION_CLINICA, cuenta, clinica, clinica.nombre, "eliminada")
    except Exception:
        Clinica.objects.filter(pk=clinica.pk).update(eliminada=False, activa=True, foto=foto, fecha_eliminacion=None)
        raise
    archivos.borrar_foto(foto, CARPETA_FOTOS)
    registro.info("Clínica %s eliminada de la lista (por %s)", clinica.codigo, cuenta.codigo)


# Foto
def cambiar_foto(identificador, archivo, cuenta) -> Clinica:
    clinica = _obtener(identificador)
    anterior = clinica.foto
    clinica.foto = archivos.guardar_foto(archivo, CARPETA_FOTOS)
    clinica.fecha_actualizacion = timezone.now()
    clinica.save(update_fields=["foto", "fecha_actualizacion"])
    try:
        _registrar(TipoEvento.CAMBIO_FOTO_CLINICA, cuenta, clinica, "foto anterior" if anterior else "", "foto nueva")
    except Exception:
        archivos.borrar_foto(clinica.foto, CARPETA_FOTOS)
        Clinica.objects.filter(pk=clinica.pk).update(foto=anterior)
        raise
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return clinica


def quitar_foto(identificador, cuenta) -> Clinica:
    clinica = _obtener(identificador)
    if not clinica.foto:
        return clinica
    anterior = clinica.foto
    clinica.foto = ""
    clinica.save(update_fields=["foto"])
    _registrar(TipoEvento.CAMBIO_FOTO_CLINICA, cuenta, clinica, "foto anterior", "sin foto")
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return clinica


# Para Personal: clínica que se asigna a un jefe o recepcionista de clínica
def clinica_asignable(identificador) -> Clinica:
    """Clínica activa y vigente por su identificador; si no, error de datos bajo el campo clinica."""
    from rest_framework.exceptions import ValidationError

    codigo = extraer_codigo(identificador) if identificador else None
    clinica = _vigentes().filter(codigo=codigo, activa=True).first() if codigo else None
    if clinica is None:
        raise ValidationError({"clinica": ["La clínica no existe o está inactiva."]})
    return clinica


def hay_clinicas_activas() -> bool:
    return _vigentes().filter(activa=True).exists()


def clinica_activa(clinica_id) -> bool:
    """Para el inicio de sesión: el personal de una clínica desactivada o eliminada no entra al panel."""
    return _vigentes().filter(pk=clinica_id, activa=True).exists()


def resumen_de(clinica_id) -> dict[str, str] | None:
    """{"identificador", "nombre"} de la clínica de una cuenta (para la sesión y la lista del personal)."""
    if clinica_id is None:
        return None
    clinica = Clinica.objects.filter(pk=clinica_id).first()
    return {"identificador": clinica.identificador, "nombre": clinica.nombre} if clinica else None
