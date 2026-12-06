"""Contrato de "socios", "membresias" y "solicitudes_codigo_socio" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

ESQUEMAS = {
    "socios": v.esquema(
        ["codigo", "nombres", "apellidos", "dni", "correo", "sede_id", "activo", "plan_id", "plan_nombre",
         "fecha_inicio", "fecha_fin"],
        {
            "codigo": v.CODIGO, "nombres": v.TEXTO_NO_VACIO, "apellidos": v.TEXTO_NO_VACIO,
            "dni": {"bsonType": "string", "pattern": "^[0-9]{8}$"},
            # En minúsculas: la app busca la cuenta del socio por su correo así
            "correo": {"bsonType": "string", "pattern": "^[^A-Z\\s]+@[^A-Z\\s]+$"},
            "telefono": v.TEXTO,
            "sede_id": v.ID, "activo": v.BOOLEANO,
            "plan_id": v.ID, "plan_nombre": v.TEXTO_NO_VACIO,
            # Días: medianoche UTC de ese día
            "fecha_inicio": v.FECHA, "fecha_fin": v.FECHA,
        },
        "Socio del gimnasio",
    ),
    "membresias": v.esquema(
        ["socio_id", "sede_id", "plan_nombre", "duracion", "unidad_duracion", "precio", "fecha_inicio", "fecha_fin",
         "tipo"],
        {
            "socio_id": v.ID, "sede_id": v.ID, "plan_nombre": v.TEXTO_NO_VACIO,
            "duracion": {**v.ENTERO, "minimum": 1}, "unidad_duracion": v.opciones("dias", "meses"),
            "precio": v.DINERO, "fecha_inicio": v.FECHA, "fecha_fin": v.FECHA,
            "tipo": v.opciones("alta", "renovacion"),
        },
        "Membresía vendida al socio",
    ),
    # El panel la crea; la app solo escribe procesando_desde, atendida_en y resultado
    "solicitudes_codigo_socio": v.esquema(
        ["socio_id", "motivo", "fecha_solicitud"],
        {
            "socio_id": v.ID, "motivo": v.opciones("alta", "reenvio"), "fecha_solicitud": v.FECHA,
            "procesando_desde": v.FECHA_O_NULO, "atendida_en": v.FECHA_O_NULO,
            "resultado": v.opciones("", "enviado", "ya_activa", "socio_no_disponible"),
        },
        "Pedido de código de activación de la cuenta del socio",
    ),
}
