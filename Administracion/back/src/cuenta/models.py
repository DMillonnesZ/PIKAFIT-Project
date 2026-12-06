"""Django busca los modelos en <app>.models: viven en persistencia/models.py."""
from cuenta.persistencia.models import (  # noqa: F401
    Administrador,
    CodigoRecuperacion,
    IntentoInicioSesion,
)
