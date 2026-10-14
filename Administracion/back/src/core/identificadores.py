"""Identificador público: código fijo aleatorio más un slug legible derivado del nombre."""
import re
import secrets

from django.utils.text import slugify

# Base32 de Crockford en minúsculas: sin i, l, o, u para evitar confusiones al leer o dictar
ALFABETO = "0123456789abcdefghjkmnpqrstvwxyz"
LONGITUD_CODIGO = 15
PATRON_CODIGO = re.compile(rf"^[{ALFABETO}]{{{LONGITUD_CODIGO}}}$")


def generar_codigo():
    """Código aleatorio criptográficamente seguro (75 bits)."""
    return "".join(secrets.choice(ALFABETO) for _ in range(LONGITUD_CODIGO))


def primera_palabra(texto):
    partes = (texto or "").split()
    return partes[0] if partes else ""


def slugificar(*partes):
    """Une las partes en minúsculas, sin tildes ni símbolos, separadas por guiones."""
    return slugify(" ".join(parte for parte in partes if parte))


def armar_identificador(slug, codigo):
    return f"{slug}-{codigo}" if slug else codigo


def extraer_codigo(texto):
    """Devuelve el código si el identificador (o el código solo) tiene formato válido; si no, None."""
    if not texto:
        return None
    codigo = str(texto).strip().lower().rsplit("-", 1)[-1]
    return codigo if PATRON_CODIGO.fullmatch(codigo) else None