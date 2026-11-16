"""Contrato de "clinicas" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

DIA = v.esquema(
    ["dia", "abierto"],
    {
        "dia": v.opciones("lunes", "martes", "miercoles", "jueves", "viernes", "sabado", "domingo"),
        "abierto": v.BOOLEANO,
        # "HH:MM", o vacío si ese día no atiende
        "apertura": {"bsonType": "string", "pattern": "^$|^([01][0-9]|2[0-3]):[0-5][0-9]$"},
        "cierre": {"bsonType": "string", "pattern": "^$|^([01][0-9]|2[0-3]):[0-5][0-9]$"},
    },
    "Día del horario de atención",
)

ESQUEMAS = {
    "clinicas": v.esquema(
        ["codigo", "nombre", "direccion", "horario", "requisitos", "activa", "eliminada"],
        {
            "codigo": v.CODIGO, "nombre": v.TEXTO_NO_VACIO, "descripcion": v.TEXTO, "direccion": v.TEXTO,
            "departamento": v.TEXTO, "provincia": v.TEXTO, "distrito": v.TEXTO,
            "latitud": v.LATITUD, "longitud": v.LONGITUD, "telefono": v.TEXTO, "correo": v.TEXTO,
            "horario": {"bsonType": "array", "maxItems": 7, "items": DIA},
            "requisitos": v.LISTA_DE_TEXTOS,
            "activa": v.BOOLEANO, "eliminada": v.BOOLEANO, "foto": v.TEXTO,
        },
        "Clínica afiliada",
    ),
}
