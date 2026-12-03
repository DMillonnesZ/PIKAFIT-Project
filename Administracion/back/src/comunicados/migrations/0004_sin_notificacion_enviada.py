"""
La notificación ya no la marca el back del socio: la web y la app consultan los comunicados nuevos con "notificar" y
los muestran como notificación del sistema. Se quita "notificacion_enviada": primero el $jsonSchema deja de pedirlo
y luego se borra de cada comunicado.
"""

from django.db import migrations

from core import validacion
from comunicados.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("comunicados", "0003_validacion_contrato"),
    ]

    operations = [
        validacion.operacion(ESQUEMAS),
        migrations.RemoveField(
            model_name="comunicado",
            name="notificacion_enviada",
        ),
    ]
