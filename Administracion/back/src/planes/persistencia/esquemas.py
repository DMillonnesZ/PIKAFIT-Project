"""Contrato de "planes" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

ESQUEMAS = {
    "planes": v.esquema(
        ["codigo", "nombre", "duracion", "unidad_duracion", "precio", "activo", "eliminado"],
        {
            "codigo": v.CODIGO, "nombre": v.TEXTO_NO_VACIO, "descripcion": v.TEXTO,
            "duracion": {**v.ENTERO, "minimum": 1},
            "unidad_duracion": v.opciones("dias", "meses"),
            "precio": v.DINERO,  # Decimal128: la app lo lee como BigDecimal, sin errores de redondeo
            "beneficios": v.LISTA_DE_TEXTOS, "foto": v.TEXTO,
            "activo": v.BOOLEANO, "eliminado": v.BOOLEANO,
        },
        "Plan de membresía",
    ),
}
