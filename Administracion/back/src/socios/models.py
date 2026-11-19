"""Django busca los modelos en <app>.models: viven en persistencia/models.py."""
from socios.persistencia.models import (  # noqa: F401
    Socio,
    TipoMembresia,
    Membresia,
    MotivoSolicitud,
    SolicitudCodigoSocio,
)
