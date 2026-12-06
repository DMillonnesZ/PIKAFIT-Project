"""
Contrato de "eventos_seguridad" con la app del socio (ver core/validacion.py): los dos backs escriben aquí sus
eventos de fuerza bruta. El correo solo se acepta enmascarado (ad***@pikafit.pe), nunca completo.
"""

from core import validacion as v

CORREO_ENMASCARADO = {"bsonType": "string", "pattern": "^([^@\\s]{0,2}\\*\\*\\*@\\S+)?$"}

ESQUEMAS = {
    "eventos_seguridad": v.esquema(
        ["fecha", "origen", "tipo", "ip"],
        {
            "fecha": v.FECHA,
            "origen": v.opciones("panel", "app"),
            "tipo": v.opciones("bloqueo_correo_ip", "bloqueo_correo", "limite_solicitudes"),
            "ip": {"bsonType": "string", "minLength": 1, "maxLength": 45},
            "correo": CORREO_ENMASCARADO,
            "zona": v.opciones("", "inicio_sesion", "verificacion", "recuperacion", "renovacion"),
            "id_solicitud": v.TEXTO,
        },
        "Evento de seguridad: bloqueo temporal o límite por IP superado",
    ),
}
