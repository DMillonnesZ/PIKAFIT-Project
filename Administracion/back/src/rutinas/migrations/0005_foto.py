"""La portada y los ejercicios aceptan foto además de GIF y video (en el modelo y en el $jsonSchema de "rutinas")."""

from django.db import migrations, models

from core import validacion
from rutinas.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("rutinas", "0004_validacion_portada"),
    ]

    operations = [
        migrations.AlterField(
            model_name="ejercicio",
            name="medio_tipo",
            field=models.CharField(
                blank=True,
                choices=[("gif", "GIF"), ("video", "Video"), ("foto", "Foto")],
                default="",
                max_length=5,
            ),
        ),
        migrations.AlterField(
            model_name="rutina",
            name="portada_tipo",
            field=models.CharField(
                blank=True,
                choices=[("gif", "GIF"), ("video", "Video"), ("foto", "Foto")],
                default="",
                max_length=5,
            ),
        ),
        validacion.operacion(ESQUEMAS),
    ]
