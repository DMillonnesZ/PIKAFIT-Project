"""
Valida en la base ($jsonSchema) los campos de "planes" que forman el contrato con la app del socio. Ver
core/validacion.py y planes/persistencia/esquemas.py.
"""

from django.db import migrations

from core import validacion
from planes.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("planes", "0002_duracion_beneficios_foto"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
