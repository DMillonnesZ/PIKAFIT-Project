"""Contrato de "sedes" con la app del socio (ver core/validacion.py)."""

from core import validacion as v

ESQUEMAS = {
    "sedes": v.esquema(
        ["codigo", "nombre", "direccion", "hora_apertura", "hora_cierre", "activa", "eliminada", "principal"],
        {
            "codigo": v.CODIGO, "nombre": v.TEXTO_NO_VACIO, "descripcion": v.TEXTO, "direccion": v.TEXTO,
            "departamento": v.TEXTO, "provincia": v.TEXTO, "distrito": v.TEXTO,
            "latitud": v.LATITUD, "longitud": v.LONGITUD,
            "telefono": v.TEXTO, "telefono_secundario": v.TEXTO, "correo": v.TEXTO,
            # Horas: el panel las guarda como fecha del 1 de enero del año 1 (la app lee solo la hora)
            "hora_apertura": v.FECHA, "hora_cierre": v.FECHA,
            "activa": v.BOOLEANO, "eliminada": v.BOOLEANO, "principal": v.BOOLEANO, "foto": v.TEXTO,
        },
        "Sede del gimnasio",
    ),
}
