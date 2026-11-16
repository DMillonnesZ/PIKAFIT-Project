"""Contrato de "maquinas" y "opciones_maquina" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

ESQUEMAS = {
    "maquinas": v.esquema(
        ["codigo", "nombre", "categoria_id", "grupos_ids", "impacto", "sede_id", "estado", "qr_token", "eliminada"],
        {
            "codigo": v.CODIGO, "nombre": v.TEXTO_NO_VACIO, "marca": v.TEXTO,
            "categoria_id": v.ID, "grupos_ids": {"bsonType": "array", "items": v.ID},
            "impacto": v.opciones("bajo", "moderado", "alto"),
            "sede_id": v.ID, "estado": v.opciones("operativa", "mantenimiento", "fuera_servicio"),
            "qr_token": v.TEXTO_NO_VACIO, "foto": v.TEXTO, "eliminada": v.BOOLEANO,
        },
        "Máquina de una sede",
    ),
    "opciones_maquina": v.esquema(
        ["codigo", "tipo", "nombre", "orden"],
        {
            "codigo": v.CODIGO, "tipo": v.opciones("categoria", "grupo_muscular"), "nombre": v.TEXTO_NO_VACIO,
            "orden": {**v.ENTERO, "minimum": 0}, "activa": v.BOOLEANO,
        },
        "Categoría o grupo muscular del catálogo de máquinas",
    ),
}
