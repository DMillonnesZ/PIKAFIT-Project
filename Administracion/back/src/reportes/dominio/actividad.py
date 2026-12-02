"""
Filtros de la bitácora en la pestaña Actividad: en qué módulo del panel ocurrió cada evento y qué acciones tiene cada
uno. Es la consulta con filtros de la bitácora (HU-008) y reemplaza al historial que tenía cada detalle (planes,
clínicas, comunicados, máquinas).
"""
from django.db import models

from bitacora.persistencia.models import TipoEvento


class Modulo(models.TextChoices):
    """En el orden del menú del panel."""

    SOCIOS = "socios", "Socios"
    PLANES = "planes", "Planes"
    PERSONAL = "personal", "Personal"
    SEDES = "sedes", "Sedes"
    CLINICAS = "clinicas", "Clínicas"
    MAQUINAS = "maquinas", "Máquinas"
    CATALOGO = "catalogo", "Catálogo"
    COMUNICADOS = "comunicados", "Comunicados"
    REPORTES = "reportes", "Reportes"
    CONFIGURACION = "configuracion", "Configuración"


# Fragmento del tipo de evento -> módulo (el primero que aparezca). Lo que no coincide es del Personal (altas, cargos,
# activación de cuentas…); asignacion_sede y asignacion_clinica también lo son: cambian la sede o clínica de una cuenta.
_FRAGMENTOS = (("rutina", Modulo.CATALOGO), ("comunicado", Modulo.COMUNICADOS), ("maquina", Modulo.MAQUINAS), ("socio", Modulo.SOCIOS),
               ("membresia", Modulo.SOCIOS), ("plan", Modulo.PLANES), ("clinica", Modulo.CLINICAS),
               ("sede", Modulo.SEDES), ("parametro", Modulo.CONFIGURACION), ("reporte", Modulo.REPORTES))


# Nombre de cada acción en el filtro: el mismo verbo con que la describe la tabla ("Registró al socio Carla…"), no el
# nombre interno del tipo de evento ("Alta de socio")
ACCIONES = {
    # Personal
    TipoEvento.ALTA_PERSONAL: "Registró personal",
    TipoEvento.CAMBIO_ROL: "Cambió un cargo",
    TipoEvento.CAMBIO_DATOS_PERSONAL: "Actualizó datos del personal",
    TipoEvento.ASIGNACION_SEDE: "Asignó una sede",
    TipoEvento.ASIGNACION_CLINICA: "Asignó una clínica",
    TipoEvento.DESACTIVACION_CUENTA: "Desactivó una cuenta",
    TipoEvento.REACTIVACION_CUENTA: "Reactivó una cuenta",
    TipoEvento.ELIMINACION_CUENTA: "Eliminó una cuenta",
    TipoEvento.REENVIO_ACTIVACION: "Reenvió un código de activación",
    TipoEvento.ACTIVACION_CUENTA: "Activó su cuenta",
    # Sedes
    TipoEvento.ALTA_SEDE: "Registró una sede",
    TipoEvento.CAMBIO_DATOS_SEDE: "Actualizó una sede",
    TipoEvento.CAMBIO_FOTO_SEDE: "Cambió la foto de una sede",
    TipoEvento.CAMBIO_SEDE_PRINCIPAL: "Cambió la sede principal",
    TipoEvento.DESACTIVACION_SEDE: "Desactivó una sede",
    TipoEvento.REACTIVACION_SEDE: "Reactivó una sede",
    TipoEvento.ELIMINACION_SEDE: "Eliminó una sede",
    # Clínicas
    TipoEvento.ALTA_CLINICA: "Registró una clínica",
    TipoEvento.CAMBIO_DATOS_CLINICA: "Actualizó una clínica",
    TipoEvento.CAMBIO_FOTO_CLINICA: "Cambió o quitó la foto de una clínica",
    TipoEvento.DESACTIVACION_CLINICA: "Desactivó una clínica",
    TipoEvento.REACTIVACION_CLINICA: "Reactivó una clínica",
    TipoEvento.ELIMINACION_CLINICA: "Eliminó una clínica",
    # Planes
    TipoEvento.ALTA_PLAN: "Creó un plan",
    TipoEvento.CAMBIO_DATOS_PLAN: "Actualizó un plan",
    TipoEvento.CAMBIO_FOTO_PLAN: "Cambió o quitó la imagen o el icono de un plan",
    TipoEvento.DESACTIVACION_PLAN: "Desactivó un plan",
    TipoEvento.REACTIVACION_PLAN: "Reactivó un plan",
    TipoEvento.ELIMINACION_PLAN: "Eliminó un plan",
    # Socios
    TipoEvento.ALTA_SOCIO: "Registró un socio",
    TipoEvento.CAMBIO_DATOS_SOCIO: "Actualizó los datos de un socio",
    TipoEvento.RENOVACION_MEMBRESIA: "Renovó una membresía",
    TipoEvento.DESACTIVACION_SOCIO: "Desactivó la cuenta de un socio",
    TipoEvento.REACTIVACION_SOCIO: "Reactivó la cuenta de un socio",
    TipoEvento.ENVIO_CODIGO_SOCIO: "Envió un código de activación a un socio",
    # Máquinas
    TipoEvento.ALTA_MAQUINA: "Registró una máquina",
    TipoEvento.CAMBIO_DATOS_MAQUINA: "Actualizó una máquina",
    TipoEvento.CAMBIO_ESTADO_MAQUINA: "Cambió el estado de una máquina",
    TipoEvento.CAMBIO_FOTO_MAQUINA: "Cambió la foto de una máquina",
    TipoEvento.ELIMINACION_MAQUINA: "Eliminó una máquina",
    TipoEvento.ALTA_OPCION_MAQUINA: "Agregó una categoría o grupo muscular",
    TipoEvento.CAMBIO_OPCION_MAQUINA: "Actualizó, activó o desactivó una categoría o grupo muscular",
    TipoEvento.ELIMINACION_OPCION_MAQUINA: "Eliminó una categoría o grupo muscular",
    # Catálogo de rutinas
    TipoEvento.ALTA_RUTINA: "Subió una rutina",
    TipoEvento.CAMBIO_RUTINA: "Actualizó una rutina",
    TipoEvento.CAMBIO_MEDIO_RUTINA: "Cambió el GIF o video de una rutina",
    TipoEvento.DESTACADO_RUTINA: "Destacó o quitó de destacadas una rutina",
    TipoEvento.ELIMINACION_RUTINA: "Eliminó una rutina",
    # Comunicados
    TipoEvento.ALTA_COMUNICADO: "Creó un comunicado",
    TipoEvento.CAMBIO_COMUNICADO: "Editó un comunicado",
    TipoEvento.PUBLICACION_COMUNICADO: "Publicó o programó un comunicado",
    TipoEvento.ARCHIVO_COMUNICADO: "Archivó un comunicado",
    TipoEvento.ELIMINACION_COMUNICADO: "Eliminó un comunicado",
    # Reportes y Configuración
    TipoEvento.DESCARGA_REPORTE: "Descargó un reporte",
    TipoEvento.CAMBIO_PARAMETRO: "Cambió un parámetro",
}


def accion_de(tipo: str) -> str:
    """Nombre de la acción en el filtro y en el encabezado del archivo."""
    return ACCIONES.get(TipoEvento(tipo), TipoEvento(tipo).label)


def modulo_de(tipo: str) -> Modulo:
    if tipo.startswith("asignacion_"):
        return Modulo.PERSONAL
    return next((modulo for fragmento, modulo in _FRAGMENTOS if fragmento in tipo), Modulo.PERSONAL)


def tipos_de(modulo: str) -> list[str]:
    """Tipos de evento de un módulo (para filtrar la bitácora en la base)."""
    return [tipo for tipo in TipoEvento.values if modulo_de(tipo) == modulo]


def opciones() -> list[dict]:
    """Módulos con sus acciones, para los filtros de la pestaña: [{valor, texto, acciones: [{valor, texto}]}]."""
    return [
        {"valor": modulo.value, "texto": modulo.label,
         "acciones": [{"valor": tipo, "texto": accion_de(tipo)} for tipo in tipos_de(modulo)]}
        for modulo in Modulo
    ]
