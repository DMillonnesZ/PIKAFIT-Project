"""
Valida en la base ($jsonSchema) los campos de "parametros" que forman el contrato con la app del socio. Ver
core/validacion.py y parametros/persistencia/esquemas.py.
"""

from django.db import migrations

from core import validacion
from parametros.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("parametros", "0002_quita_bloqueo_de_acceso"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
    ]
