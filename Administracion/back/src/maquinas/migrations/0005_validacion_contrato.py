"""
Valida en la base ($jsonSchema) los campos de "maquinas" que forman el contrato con la app del socio. Ver
core/validacion.py y maquinas/esquemas.py.
"""

from django.db import migrations

from core import validacion
from maquinas.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("maquinas", "0004_indices_consultas"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
