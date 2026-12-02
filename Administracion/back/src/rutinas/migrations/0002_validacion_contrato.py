"""
Valida en la base ($jsonSchema) los campos de "rutinas" que forman el contrato con la app del socio. Ver
core/validacion.py y rutinas/persistencia/esquemas.py.
"""

from django.db import migrations

from core import validacion
from rutinas.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("rutinas", "0001_inicial"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
