"""Contrato de "parametros" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

ESQUEMAS = {
    "parametros": v.esquema(
        ["clave", "valor"],
        {"clave": v.TEXTO_NO_VACIO, "valor": {**v.ENTERO, "minimum": 0}},
        "Parámetro del sistema cambiado desde Configuración",
    ),
}
