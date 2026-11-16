"""
Departamentos, provincias y distritos del Perú (ubigeo del INEI) para la dirección de las sedes.

El catálogo está en datos/ubigeo.json (ordenado alfabéticamente). El back lo entrega al panel para las listas
y valida con él que la provincia pertenezca al departamento y el distrito a la provincia.
"""
import json
import unicodedata
from functools import lru_cache
from pathlib import Path

RUTA_CATALOGO = Path(__file__).resolve().parent / "datos" / "ubigeo.json"


def clave(texto: str) -> str:
    """Para comparar nombres sin importar mayúsculas, tildes ni espacios de más ("lurín" == "Lurin")."""
    sin_tildes = "".join(c for c in unicodedata.normalize("NFD", texto) if unicodedata.category(c) != "Mn")
    return " ".join(sin_tildes.lower().split())


@lru_cache(maxsize=1)
def catalogo() -> list[dict]:
    """[{"nombre": "Lima", "provincias": [{"nombre": "Lima", "distritos": ["Ancón", ...]}, ...]}, ...]"""
    with RUTA_CATALOGO.open(encoding="utf-8") as archivo:
        return json.load(archivo)


def _buscar(opciones: list, nombre: str, campo: str | None = "nombre"):
    objetivo = clave(nombre)
    for opcion in opciones:
        if clave(opcion[campo] if campo else opcion) == objetivo:
            return opcion
    return None


def normalizar(departamento: str, provincia: str, distrito: str) -> tuple[str, str, str]:
    """
    Nombres oficiales de la combinación (con sus tildes) o ValueError con el campo que no corresponde:
    ("provincia", mensaje) si no es del departamento, ("distrito", mensaje) si no es de la provincia.
    """
    encontrado_dep = _buscar(catalogo(), departamento)
    if encontrado_dep is None:
        raise ValueError("departamento", "Elige un departamento de la lista.")
    encontrada_prov = _buscar(encontrado_dep["provincias"], provincia)
    if encontrada_prov is None:
        raise ValueError("provincia", f"Elige una provincia de {encontrado_dep['nombre']}.")
    encontrado_dist = _buscar(encontrada_prov["distritos"], distrito, campo=None)
    if encontrado_dist is None:
        raise ValueError("distrito", f"Elige un distrito de la provincia {encontrada_prov['nombre']}.")
    return encontrado_dep["nombre"], encontrada_prov["nombre"], encontrado_dist


def aplicar(objeto) -> None:
    """
    Deja departamento, provincia y distrito del objeto (sede o clínica) con su nombre oficial,
    o lanza un error de datos bajo el campo que no corresponde.
    """
    from rest_framework.exceptions import ValidationError

    try:
        objeto.departamento, objeto.provincia, objeto.distrito = normalizar(
            objeto.departamento, objeto.provincia, objeto.distrito
        )
    except ValueError as error:
        campo, mensaje = error.args
        raise ValidationError({campo: [mensaje]}) from None
