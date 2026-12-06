"""
Valida en la base ($jsonSchema) los campos de "sedes" que forman el contrato con la app del socio. Ver
core/validacion.py y sedes/persistencia/esquemas.py.
"""

from django.db import migrations

from core import validacion
from sedes.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("sedes", "0001_inicial"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
