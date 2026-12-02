"""
Atenciones del socio en las clínicas ("atenciones_clinica", colección del back del socio).

Contrato: la app crea la solicitud (codigo, socio_id, clinica_id, estado "pendiente", creada_en, vence_en al final del
día) y la marca "atendida" (atendida_en) cuando el socio escanea el QR. El panel solo lee y escribe "qr":
{token_hash (SHA-256 del token), expira, generado_por, generado_por_nombre}. Mongo borra solas las pendientes
vencidas (índice TTL parcial de la app); las atendidas quedan de historial.
"""
import hashlib
from datetime import datetime

from django.conf import settings
from django.db import connection
from django.utils import timezone

COLECCION = "atenciones_clinica"
PENDIENTE = "pendiente"
ATENDIDA = "atendida"


def _coleccion():
    return connection.database[COLECCION]


def pendientes(clinica_id, socios_ids=None, saltar=0, limite=8):
    """(filas, total) de las pendientes vigentes de la clínica (de unos socios, si se indican), en orden de llegada."""
    filtro = {"clinica_id": clinica_id, "estado": PENDIENTE, "vence_en": {"$gt": timezone.now()}}
    if socios_ids is not None:
        filtro["socio_id"] = {"$in": list(socios_ids)}
    total = _coleccion().count_documents(filtro)
    filas = list(_coleccion().find(filtro).sort([("creada_en", 1), ("_id", 1)]).skip(saltar).limit(limite))
    return filas, total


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


def _filtro_atendidas(clinica_id, desde: datetime | None, hasta: datetime | None, socios_ids=None) -> dict:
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
    return filtro


def atendidas(clinica_id, desde: datetime | None, hasta: datetime | None, socios_ids=None, saltar=0, limite=20):
    """(filas, total) de las atendidas de la clínica en el rango, la más reciente primero."""
    filtro = _filtro_atendidas(clinica_id, desde, hasta, socios_ids)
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


def socios_recientes(clinica_id, estado, desde: datetime | None = None, limite: int = 8) -> tuple[list, int]:
    """
    (ids, total) de los socios distintos con atenciones en ese estado (pendientes vigentes o atendidas desde esa
    fecha), el de la más reciente primero.
    """
    filtro: dict = {"clinica_id": clinica_id, "estado": estado}
    if estado == PENDIENTE:
        filtro["vence_en"] = {"$gt": timezone.now()}
    if desde is not None:
        filtro["atendida_en"] = {"$gte": desde}
    momento = "$creada_en" if estado == PENDIENTE else "$atendida_en"
    resultado = next(_coleccion().aggregate([
        {"$match": filtro},
        {"$group": {"_id": "$socio_id", "ultima": {"$max": momento}}},
        {"$sort": {"ultima": -1, "_id": 1}},
        {"$facet": {"ids": [{"$limit": limite}], "total": [{"$count": "total"}]}},
    ]))
    return [fila["_id"] for fila in resultado["ids"]], resultado["total"][0]["total"] if resultado["total"] else 0


# Estadísticas del jefe de la clínica (atendidas en [desde, hasta), con la hora de Lima)
def totales(clinica_id, desde: datetime, hasta: datetime) -> dict[str, int]:
    """Atenciones y socios distintos atendidos en el rango."""
    filtro = _filtro_atendidas(clinica_id, desde, hasta)
    return {"atenciones": _coleccion().count_documents(filtro),
            "socios": len(_coleccion().distinct("socio_id", filtro))}


def _agrupar(clinica_id, desde: datetime, hasta: datetime, clave) -> dict:
    filas = _coleccion().aggregate([
        {"$match": _filtro_atendidas(clinica_id, desde, hasta)},
        {"$group": {"_id": clave, "total": {"$sum": 1}}},
    ])
    return {fila["_id"]: fila["total"] for fila in filas}


def por_dia(clinica_id, desde: datetime, hasta: datetime) -> dict[str, int]:
    """{"2026-11-20": 3, ...}: solo los días con atenciones."""
    return _agrupar(clinica_id, desde, hasta, {"$dateToString": {
        "format": "%Y-%m-%d", "date": "$atendida_en", "timezone": settings.TIME_ZONE}})


def por_hora(clinica_id, desde: datetime, hasta: datetime) -> dict[int, int]:
    """{9: 4, 10: 7, ...}: solo las horas con atenciones."""
    return _agrupar(clinica_id, desde, hasta, {"$hour": {"date": "$atendida_en", "timezone": settings.TIME_ZONE}})


def por_recepcionista(clinica_id, desde: datetime, hasta: datetime) -> list[dict]:
    """[{codigo, nombre, total}]: quién generó el QR de cada atención, de más a menos."""
    filas = _coleccion().aggregate([
        {"$match": _filtro_atendidas(clinica_id, desde, hasta)},
        {"$sort": {"atendida_en": 1}},
        {"$group": {"_id": "$qr.generado_por", "nombre": {"$last": "$qr.generado_por_nombre"},
                    "total": {"$sum": 1}}},
        {"$sort": {"total": -1, "nombre": 1}},
    ])
    return [{"codigo": fila["_id"], "nombre": fila["nombre"], "total": fila["total"]} for fila in filas]


def por_socio(clinica_id, desde: datetime | None, hasta: datetime | None, socios_ids=None, saltar=0, limite=20):
    """(filas, total) con {socio_id, visitas, ultima} por socio atendido, el más reciente primero."""
    resultado = next(_coleccion().aggregate([
        {"$match": _filtro_atendidas(clinica_id, desde, hasta, socios_ids)},
        {"$group": {"_id": "$socio_id", "visitas": {"$sum": 1}, "ultima": {"$max": "$atendida_en"}}},
        {"$sort": {"ultima": -1, "_id": 1}},
        {"$facet": {"filas": [{"$skip": saltar}, {"$limit": limite}], "total": [{"$count": "total"}]}},
    ]))
    filas = [{"socio_id": fila["_id"], "visitas": fila["visitas"], "ultima": fila["ultima"]}
             for fila in resultado["filas"]]
    return filas, resultado["total"][0]["total"] if resultado["total"] else 0
