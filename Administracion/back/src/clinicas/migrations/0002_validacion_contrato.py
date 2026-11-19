"""
Valida en la base ($jsonSchema) los campos de "clinicas" que forman el contrato con la app del socio. Ver
core/validacion.py y clinicas/persistencia/esquemas.py.
"""

from django.db import migrations

from core import validacion
from clinicas.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("clinicas", "0001_inicial"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
