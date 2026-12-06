"""
Pases QR del socio ("pases_socio", colección del back del socio). Contrato: la app guarda socio_id, el SHA-256 del
token (token_hash), creado_en y expira; el panel solo busca el pase y lo marca como usado (usado_en y usado_en_sede).
Un pase sirve una sola vez y hasta su fecha "expira"; Mongo borra solos los vencidos (índice TTL de la app).
"""
import hashlib

from django.db import connection
from django.utils import timezone

COLECCION = "pases_socio"


def _hash(token: str) -> str:
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def vigente(token: str):
    """socio_id del pase si existe, no venció y no se usó; si no, None. No lo consume."""
    pase = connection.database[COLECCION].find_one(
        {"token_hash": _hash(token), "expira": {"$gt": timezone.now()}, "usado_en": None},
        {"socio_id": 1},
    )
    return pase["socio_id"] if pase else None


def usar(token: str, sede_id) -> bool:
    """Lo marca como usado en la sede; False si otro lector lo usó un instante antes (un solo uso)."""
    resultado = connection.database[COLECCION].update_one(
        {"token_hash": _hash(token), "expira": {"$gt": timezone.now()}, "usado_en": None},
        {"$set": {"usado_en": timezone.now(), "usado_en_sede": sede_id}},
    )
    return resultado.modified_count == 1
