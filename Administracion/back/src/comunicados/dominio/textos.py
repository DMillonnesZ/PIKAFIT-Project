"""
Textos de la bitácora de comunicados (para "Última actividad", Inicio y el historial de cada comunicado).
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

VERBOS_ALTA = {"borrador": "Guardó el borrador", "programado": "Programó el comunicado",
               "publicado": "Publicó el comunicado"}


def actividad(registro) -> str:
    """Con el título: "Publicó el comunicado «Horario de feriado»"."""
    titulo = f"«{registro.valor_anterior}»"
    if registro.tipo in (TipoEvento.ALTA_COMUNICADO, TipoEvento.PUBLICACION_COMUNICADO):
        return f"{VERBOS_ALTA.get(registro.valor_nuevo, 'Publicó el comunicado')} {titulo}"
    if registro.tipo == TipoEvento.ARCHIVO_COMUNICADO:
        return f"Archivó el comunicado {titulo}"
    if registro.tipo == TipoEvento.ELIMINACION_COMUNICADO:
        return f"Eliminó el comunicado {titulo}"
    if registro.valor_nuevo == "pasó a borrador":
        return f"Pasó a borrador el comunicado {titulo}"
    return f"Editó el comunicado {titulo}"


def historial(registro) -> str:
    """Sin el título (ya se ve en el detalle): "Lo programó", "Cambió: título, mensaje"."""
    if registro.tipo in (TipoEvento.ALTA_COMUNICADO, TipoEvento.PUBLICACION_COMUNICADO):
        return {"borrador": "Lo guardó como borrador", "programado": "Lo programó"}.get(registro.valor_nuevo,
                                                                                         "Lo publicó")
    if registro.tipo == TipoEvento.ARCHIVO_COMUNICADO:
        return "Lo archivó"
    if registro.valor_nuevo == "pasó a borrador":
        return "Lo pasó a borrador"
    return registro.valor_nuevo
