"""Contrato de "comunicados" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

ESQUEMAS = {
    "comunicados": v.esquema(
        ["codigo", "titulo", "mensaje", "tipo", "borrador", "archivado", "notificar", "notificacion_enviada"],
        {
            "codigo": v.CODIGO, "titulo": v.TEXTO_NO_VACIO, "mensaje": v.TEXTO_NO_VACIO,
            "tipo": v.opciones("aviso", "promocion", "evento", "mantenimiento"), "foto": v.TEXTO,
            "sede_id": v.ID_O_NULO,  # null: para todas las sedes
            "borrador": v.BOOLEANO, "fecha_publicacion": v.FECHA_O_NULO, "visible_hasta": v.FECHA_O_NULO,
            "archivado": v.BOOLEANO, "notificar": v.BOOLEANO, "notificacion_enviada": v.BOOLEANO,
        },
        "Comunicado para los socios",
    ),
}
