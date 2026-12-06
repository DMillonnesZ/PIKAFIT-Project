"""
Valida en la base ($jsonSchema) los campos de "socios" que forman el contrato con la app del socio. Ver
core/validacion.py y socios/persistencia/esquemas.py.
"""

from django.db import migrations

from core import validacion
from socios.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("socios", "0004_indices_consultas"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
