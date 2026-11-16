"""
Valida en la base ($jsonSchema) los campos de "comunicados" que forman el contrato con la app del socio. Ver
core/validacion.py y comunicados/esquemas.py.
"""

from django.db import migrations

from core import validacion
from comunicados.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("comunicados", "0002_indices_consultas"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
