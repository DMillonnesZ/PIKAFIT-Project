"""
Textos de la bitácora de comunicados (para "Última actividad", Inicio y la Actividad de Reportes).
En cada registro: "afectado" es el código del comunicado, "valor_anterior" su título y "valor_nuevo" lo que pasó.
"""
from bitacora.persistencia.models import TipoEvento

TIPOS = (
    TipoEvento.ALTA_COMUNICADO,
    TipoEvento.CAMBIO_COMUNICADO,
    TipoEvento.PUBLICACION_COMUNICADO,
    TipoEvento.ARCHIVO_COMUNICADO,
    TipoEvento.ELIMINACION_COMUNICADO,
)

# Cada texto empieza con el mismo verbo que su acción en el filtro de la bitácora (reportes.dominio.actividad)
VERBOS_ALTA = {"borrador": "Creó como borrador", "programado": "Creó y programó", "publicado": "Creó y publicó"}
VERBOS_PUBLICACION = {"programado": "Programó", "publicado": "Publicó"}


def actividad(registro) -> str:
    """Con el título: "Publicó el comunicado «Horario de feriado»"."""
    titulo = f"«{registro.valor_anterior}»"
    if registro.tipo == TipoEvento.ALTA_COMUNICADO:
        return f"{VERBOS_ALTA.get(registro.valor_nuevo, 'Creó y publicó')} el comunicado {titulo}"
    if registro.tipo == TipoEvento.PUBLICACION_COMUNICADO:
        return f"{VERBOS_PUBLICACION.get(registro.valor_nuevo, 'Publicó')} el comunicado {titulo}"
    if registro.tipo == TipoEvento.ARCHIVO_COMUNICADO:
        return f"Archivó el comunicado {titulo}"
    if registro.tipo == TipoEvento.ELIMINACION_COMUNICADO:
        return f"Eliminó el comunicado {titulo}"
    if registro.valor_nuevo == "pasó a borrador":
        detalle = "lo pasó a borrador"
    elif registro.valor_nuevo == "Quitó la imagen":
        detalle = "quitó la imagen"
    else:
        detalle = registro.valor_nuevo.removeprefix("Cambió:").strip() if registro.valor_nuevo.startswith("Cambió:") \
            else ""
    return f"Editó el comunicado {titulo}" + (f" ({detalle})" if detalle else "")

