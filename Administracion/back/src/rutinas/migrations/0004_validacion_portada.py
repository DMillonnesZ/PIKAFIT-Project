"""Agrega la portada de la rutina al contrato ($jsonSchema) de "rutinas" (ver rutinas/persistencia/esquemas.py)."""

from django.db import migrations

from core import validacion
from rutinas.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("rutinas", "0003_portada"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
