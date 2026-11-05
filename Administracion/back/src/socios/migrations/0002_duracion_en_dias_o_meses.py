"""La copia de la duración en cada membresía pasa a duracion + unidad_duracion (los planes ya admiten días)."""
from django.db import migrations, models


def copiar_duracion(apps, schema_editor):
    schema_editor.connection.database["membresias"].update_many(
        {"duracion_meses": {"$exists": True}},
        [{"$set": {"duracion": "$duracion_meses", "unidad_duracion": "meses"}}],
    )


def devolver_duracion(apps, schema_editor):
    schema_editor.connection.database["membresias"].update_many(
        {"duracion": {"$exists": True}}, [{"$set": {"duracion_meses": "$duracion"}}]
    )


class Migration(migrations.Migration):

    dependencies = [
        ("socios", "0001_inicial"),
    ]

    operations = [
        migrations.AddField(
            model_name="membresia",
            name="duracion",
            field=models.PositiveSmallIntegerField(default=1),
            preserve_default=False,
        ),
        migrations.AddField(
            model_name="membresia",
            name="unidad_duracion",
            field=models.CharField(default="meses", max_length=5),
        ),
        migrations.RunPython(copiar_duracion, devolver_duracion),
        migrations.RemoveField(
            model_name="membresia",
            name="duracion_meses",
        ),
    ]
