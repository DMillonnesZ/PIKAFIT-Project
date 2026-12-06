"""Las rutinas ya no se destacan: se quita el campo, el índice se rehace sin él y el $jsonSchema se actualiza."""

from django.db import migrations, models

from core import validacion
from rutinas.persistencia.esquemas import ESQUEMAS


class Migration(migrations.Migration):

    dependencies = [
        ("rutinas", "0005_foto"),
    ]

    operations = [
        migrations.RemoveIndex(
            model_name="rutina",
            name="rutina_catalogo",
        ),
        migrations.RemoveField(
            model_name="rutina",
            name="destacada",
        ),
        migrations.AddIndex(
            model_name="rutina",
            index=models.Index(
                fields=["eliminada", "fecha_creacion"], name="rutina_catalogo"
            ),
        ),
        validacion.operacion(ESQUEMAS),
    ]
