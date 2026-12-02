"""
Foto, GIF o video corto de la portada y de cada ejercicio (carpeta "rutinas" de MEDIA_ROOT).

No se confía en la extensión ni en el tipo que envía el navegador: las imágenes se abren con Pillow y el video se
reconoce por su cabecera (MP4 o WebM). El GIF y el video se guardan tal cual (el GIF animado no se vuelve a
codificar); la foto (JPG, PNG o WebP) se gira según su EXIF, se reduce y se guarda como WebP sin metadatos. Todos con
un nombre aleatorio; el archivo se sirve con su tipo exacto.
"""
import re
import secrets
from io import BytesIO
from pathlib import Path

from django.conf import settings
from PIL import Image, ImageOps, UnidentifiedImageError
from rest_framework.exceptions import ValidationError

from core.excepciones import ArchivoMuyGrande
from rutinas.dominio.constantes import CARPETA_MEDIOS, MAXIMO_MEDIO_MB, TipoMedio

TIPOS_CONTENIDO = {"gif": "image/gif", "mp4": "video/mp4", "webm": "video/webm", "webp": "image/webp"}
PATRON_NOMBRE = re.compile(r"^[0-9a-f]{32}\.(gif|mp4|webm|webp)$")
PIXELES_MAXIMOS = 4_000_000  # por cuadro: un GIF de ejercicio no necesita más
PIXELES_MAXIMOS_FOTO = 40_000_000  # más que esto no es una foto normal (evita "bombas" de descompresión)
FORMATOS_FOTO = {"JPEG", "PNG", "WEBP"}
LADO_MAXIMO_FOTO = 1600
CALIDAD_FOTO = 85
MENSAJE_FORMATO = "Sube una foto (JPG, PNG o WebP), un GIF o un video corto MP4 o WebM."


def _carpeta() -> Path:
    ruta = Path(settings.MEDIA_ROOT) / CARPETA_MEDIOS
    ruta.mkdir(parents=True, exist_ok=True)
    return ruta


def _extension(datos: bytes) -> str | None:
    """gif, mp4 o webm según el contenido; None si no es ninguno."""
    if datos[4:8] == b"ftyp":
        return "mp4"
    if datos[:4] == b"\x1a\x45\xdf\xa3":
        return "webm"
    if datos[:6] in (b"GIF87a", b"GIF89a"):
        try:
            with Image.open(BytesIO(datos)) as imagen:
                ancho, alto = imagen.size
                imagen.verify()
        except (UnidentifiedImageError, OSError, Image.DecompressionBombError, SyntaxError):
            return None
        return "gif" if ancho * alto <= PIXELES_MAXIMOS else None
    return None


def _foto(datos: bytes) -> bytes | None:
    """La foto lista como WebP; None si no es una foto JPG, PNG o WebP válida."""
    try:
        with Image.open(BytesIO(datos)) as prueba:
            formato = prueba.format
            ancho, alto = prueba.size
            prueba.verify()  # detecta archivos cortados o alterados
        if formato not in FORMATOS_FOTO or ancho * alto > PIXELES_MAXIMOS_FOTO:
            return None
        with Image.open(BytesIO(datos)) as imagen:
            imagen = ImageOps.exif_transpose(imagen).convert("RGB")
            imagen.thumbnail((LADO_MAXIMO_FOTO, LADO_MAXIMO_FOTO))
            salida = BytesIO()
            imagen.save(salida, "WEBP", quality=CALIDAD_FOTO)
    except (UnidentifiedImageError, OSError, Image.DecompressionBombError, SyntaxError):
        return None
    return salida.getvalue()


def guardar(datos: bytes) -> tuple[str, str]:
    """Valida y guarda el archivo; devuelve su nombre y si es foto, gif o video."""
    if len(datos) > MAXIMO_MEDIO_MB * 1024 * 1024:
        texto = f"El archivo supera el tamaño máximo de {MAXIMO_MEDIO_MB} MB."
        raise ArchivoMuyGrande(texto, errores={"medio": [texto]})
    extension = _extension(datos)
    if extension is None:
        datos = _foto(datos)
        if datos is None:
            raise ValidationError({"medio": [MENSAJE_FORMATO]})
        extension = "webp"
    nombre = f"{secrets.token_hex(16)}.{extension}"
    (_carpeta() / nombre).write_bytes(datos)
    tipos = {"gif": TipoMedio.GIF, "webp": TipoMedio.FOTO}
    return nombre, tipos.get(extension, TipoMedio.VIDEO)


def borrar(nombre: str) -> None:
    if nombre and PATRON_NOMBRE.fullmatch(nombre):
        (_carpeta() / nombre).unlink(missing_ok=True)


def ruta(nombre: str) -> tuple[Path, str] | None:
    """Ruta y tipo de contenido si el nombre tiene el formato que genera guardar() y existe; si no, None."""
    if not PATRON_NOMBRE.fullmatch(nombre):
        return None
    archivo = _carpeta() / nombre
    return (archivo, TIPOS_CONTENIDO[nombre.rsplit(".", 1)[1]]) if archivo.is_file() else None
