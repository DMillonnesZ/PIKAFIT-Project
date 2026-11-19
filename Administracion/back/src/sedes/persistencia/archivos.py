"""
Fotos de las sedes y de las clínicas: validación, conversión y almacenamiento (cada una en su carpeta de MEDIA_ROOT).

El archivo se abre con Pillow (no se confía en la extensión ni en el tipo que envía el navegador), se gira según su
EXIF, se reduce y se guarda como WebP con un nombre aleatorio. Al volver a codificarla se descartan los metadatos
(incluida la ubicación GPS de la cámara) y cualquier contenido extra que traiga el archivo.
"""
import secrets
from io import BytesIO
from pathlib import Path

from django.conf import settings
from PIL import Image, ImageOps, UnidentifiedImageError
from rest_framework.exceptions import ValidationError

from core.excepciones import ArchivoMuyGrande
from parametros.dominio.catalogo import CLAVE_ARCHIVO_TAMANO_MAXIMO_MB
from parametros.aplicacion.services import obtener_valor

from sedes.dominio.constantes import CALIDAD_FOTO, CARPETA_FOTOS, FORMATOS_FOTO, LADO_MAXIMO_FOTO

PIXELES_MAXIMOS = 40_000_000  # más que esto no es una foto normal: se rechaza (evita "bombas" de descompresión)
MENSAJE_FORMATO = "La foto debe ser una imagen JPG, PNG o WebP."


def carpeta(nombre: str = CARPETA_FOTOS) -> Path:
    ruta = Path(settings.MEDIA_ROOT) / nombre
    ruta.mkdir(parents=True, exist_ok=True)
    return ruta


def guardar_foto(archivo, destino: str = CARPETA_FOTOS) -> str:
    """Valida y guarda la foto; devuelve el nombre del archivo nuevo."""
    maximo_mb = obtener_valor(CLAVE_ARCHIVO_TAMANO_MAXIMO_MB)
    if archivo.size > maximo_mb * 1024 * 1024:
        raise ArchivoMuyGrande(f"La foto supera el tamaño máximo de {maximo_mb} MB.", errores={"foto": [
            f"La foto supera el tamaño máximo de {maximo_mb} MB."]})

    datos = archivo.read()
    try:
        with Image.open(BytesIO(datos)) as prueba:
            formato = prueba.format
            ancho, alto = prueba.size
            prueba.verify()  # detecta archivos cortados o alterados
        if formato not in FORMATOS_FOTO or ancho * alto > PIXELES_MAXIMOS:
            raise ValidationError({"foto": [MENSAJE_FORMATO]})
        with Image.open(BytesIO(datos)) as imagen:
            imagen = ImageOps.exif_transpose(imagen)
            imagen = imagen.convert("RGB")
            imagen.thumbnail((LADO_MAXIMO_FOTO, LADO_MAXIMO_FOTO))
            nombre = f"{secrets.token_hex(16)}.webp"
            imagen.save(carpeta(destino) / nombre, "WEBP", quality=CALIDAD_FOTO)
    except (UnidentifiedImageError, OSError, Image.DecompressionBombError, SyntaxError):
        raise ValidationError({"foto": [MENSAJE_FORMATO]})
    return nombre


def borrar_foto(nombre: str, destino: str = CARPETA_FOTOS) -> None:
    if nombre:
        (carpeta(destino) / nombre).unlink(missing_ok=True)


def ruta_foto(nombre: str, destino: str = CARPETA_FOTOS) -> Path | None:
    """Ruta del archivo si el nombre tiene el formato que genera guardar_foto y existe; si no, None."""
    if len(nombre) != 37 or not nombre.endswith(".webp") or not all(c in "0123456789abcdef" for c in nombre[:32]):
        return None
    ruta = carpeta(destino) / nombre
    return ruta if ruta.is_file() else None
