"""
Atenciones del socio en las clínicas ("atenciones_clinica", colección del back del socio).

Contrato: la app crea la solicitud (codigo, socio_id, clinica_id, estado "pendiente", creada_en, vence_en al final del
día) y la marca "atendida" (atendida_en) cuando el socio escanea el QR. El panel solo lee y escribe "qr":
{token_hash (SHA-256 del token), expira, generado_por, generado_por_nombre}. Mongo borra solas las pendientes
vencidas (índice TTL parcial de la app); las atendidas quedan de historial.
"""
import hashlib
from datetime import datetime

from django.db import connection
from django.utils import timezone

COLECCION = "atenciones_clinica"
PENDIENTE = "pendiente"
ATENDIDA = "atendida"


def _coleccion():
    return connection.database[COLECCION]


def pendientes(clinica_id, socios_ids=None) -> list[dict]:
    """Pendientes vigentes de la clínica (de unos socios, si se indican), en orden de llegada."""
    filtro = {"clinica_id": clinica_id, "estado": PENDIENTE, "vence_en": {"$gt": timezone.now()}}
    if socios_ids is not None:
        filtro["socio_id"] = {"$in": list(socios_ids)}
    return list(_coleccion().find(filtro).sort("creada_en", 1))


def de_la_clinica(clinica_id, codigo) -> dict | None:
    return _coleccion().find_one({"clinica_id": clinica_id, "codigo": codigo})


def poner_qr(clinica_id, codigo, token: str, expira: datetime, cuenta) -> bool:
    """Guarda el hash del QR nuevo (reemplaza el anterior) si la solicitud sigue pendiente y vigente."""
    resultado = _coleccion().update_one(
        {"clinica_id": clinica_id, "codigo": codigo, "estado": PENDIENTE, "vence_en": {"$gt": timezone.now()}},
        {"$set": {"qr": {"token_hash": hashlib.sha256(token.encode("utf-8")).hexdigest(), "expira": expira,
                         "generado_por": cuenta.codigo, "generado_por_nombre": cuenta.nombre_completo}}},
    )
    return resultado.matched_count == 1


def atendidas(clinica_id, desde: datetime | None, hasta: datetime | None, socios_ids=None, saltar=0, limite=20):
    """(filas, total) de las atendidas de la clínica en el rango, la más reciente primero."""
    filtro: dict = {"clinica_id": clinica_id, "estado": ATENDIDA}
    rango = {}
    if desde is not None:
        rango["$gte"] = desde
    if hasta is not None:
        rango["$lt"] = hasta
    if rango:
        filtro["atendida_en"] = rango
    if socios_ids is not None:
        filtro["socio_id"] = {"$in": list(socios_ids)}
    total = _coleccion().count_documents(filtro)
    filas = list(_coleccion().find(filtro).sort("atendida_en", -1).skip(saltar).limit(limite))
    return filas, total


def contar(clinica_id, estado, desde: datetime | None = None) -> int:
    filtro: dict = {"clinica_id": clinica_id, "estado": estado}
    if estado == PENDIENTE:
        filtro["vence_en"] = {"$gt": timezone.now()}
    if desde is not None:
        filtro["atendida_en"] = {"$gte": desde}
    return _coleccion().count_documents(filtro)
