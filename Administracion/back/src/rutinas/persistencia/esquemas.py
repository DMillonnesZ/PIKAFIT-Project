"""Contrato de "rutinas" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

EJERCICIO = {
    "bsonType": "object",
    "required": ["clave", "nombre", "maquina_id", "series", "repeticiones"],
    "properties": {
        "clave": v.TEXTO_NO_VACIO, "nombre": v.TEXTO_NO_VACIO, "maquina_id": v.ID,
        "series": {**v.ENTERO, "minimum": 1}, "repeticiones": v.TEXTO_NO_VACIO,
        "descanso_segundos": {**v.ENTERO, "minimum": 0}, "medio": v.TEXTO, "medio_tipo": v.opciones("", "gif", "video", "foto"),
    },
}

ESQUEMAS = {
    "rutinas": v.esquema(
        ["codigo", "nombre", "objetivo", "nivel", "duracion_minutos", "sede_id", "ejercicios", "eliminada"],
        {
            "codigo": v.CODIGO, "nombre": v.TEXTO_NO_VACIO, "descripcion": v.TEXTO,
            "objetivo": v.opciones("perdida_grasa", "hipertrofia", "movilidad", "rehabilitacion", "fuerza"),
            "nivel": v.opciones("principiante", "intermedio", "avanzado"),
            "duracion_minutos": {**v.ENTERO, "minimum": 1}, "sede_id": v.ID,
            "ejercicios": {"bsonType": "array", "items": EJERCICIO},
            "portada": v.TEXTO, "portada_tipo": v.opciones("", "gif", "video", "foto"),
            "destacada": v.BOOLEANO, "eliminada": v.BOOLEANO,
        },
        "Rutina del catálogo con sus ejercicios",
    ),
}
