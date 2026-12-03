"""
Enlaces a los archivos públicos que sirve el panel (fotos y medios). La URL sale del nombre de su ruta en urls.py,
nunca se escribe a mano: si la ruta cambia, los enlaces cambian con ella.
"""
from django.urls import reverse


def url_archivo(nombre_ruta: str, nombre: str | None, request=None) -> str | None:
    """URL absoluta del archivo (relativa si no hay petición); None si no hay archivo."""
    if not nombre:
        return None
    ruta = reverse(nombre_ruta, kwargs={"nombre": nombre})
    return request.build_absolute_uri(ruta) if request else ruta
