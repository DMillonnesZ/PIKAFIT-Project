"""Roles y cargos del personal. Fuente única: la usan el modelo, el JWT, los permisos y lo que se muestra."""
from django.db import models


class Rol(models.TextChoices):
    """Lo que puede hacer la cuenta en el panel (se guarda en la base y viaja en el token)."""

    ADMINISTRADOR_GIMNASIO = "administrador_gimnasio", "Personal del gimnasio"
    ADMINISTRADOR_CLINICA = "administrador_clinica", "Jefe de clínica"
    RECEPCIONISTA_CLINICA = "recepcionista_clinica", "Recepcionista"


class Cargo(models.TextChoices):
    """
    Nombre visible de cada cuenta. El personal del gimnasio se divide por su sede: en la principal (o sin sede) es la
    gerencia general y ve todo; en otra sede, es el jefe de esa sede. No se guarda: se calcula con la sede principal
    vigente, así que cambiar la sede principal cambia el cargo de inmediato.
    """

    GERENTE_GENERAL = "gerente_general", "Gerente general"
    JEFE_SEDE = "jefe_sede", "Jefe de sede"
    JEFE_CLINICA = "jefe_clinica", "Jefe de clínica"
    RECEPCIONISTA = "recepcionista", "Recepcionista"


ROLES_CLINICA = {Rol.ADMINISTRADOR_CLINICA, Rol.RECEPCIONISTA_CLINICA}
# Los que registra la gerencia general en Personal; los recepcionistas los registra el jefe de cada clínica
CARGOS_DEL_GIMNASIO = (Cargo.GERENTE_GENERAL, Cargo.JEFE_SEDE, Cargo.JEFE_CLINICA)
