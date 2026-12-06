"""Django busca los modelos en <app>.models: viven en persistencia/models.py."""
from maquinas.persistencia.models import (  # noqa: F401
    nuevo_token_qr,
    OpcionMaquina,
    Maquina,
)
