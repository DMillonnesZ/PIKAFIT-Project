"""Django busca los modelos en <app>.models: viven en persistencia/models.py."""
from bitacora.persistencia.models import (  # noqa: F401
    TipoEvento,
    BitacoraInalterable,
    RegistroBitacora,
    TipoEventoSeguridad,
    OrigenEvento,
    EventoSeguridad,
)
