"""
Duración en días o meses (para pases diarios), beneficios y foto del plan.

duracion_meses pasa a duracion + unidad_duracion: los planes ya guardados conservan su duración en meses.
"""
from django.db import migrations, models


def copiar_duracion(apps, schema_editor):
    planes = schema_editor.connection.database["planes"]
    planes.update_many(
        {"duracion_meses": {"$exists": True}},
        [{"$set": {"duracion": "$duracion_meses", "unidad_duracion": "meses"}}],
    )
    planes.update_many({"beneficios": {"$exists": False}}, {"$set": {"beneficios": []}})
    planes.update_many({"foto": {"$exists": False}}, {"$set": {"foto": ""}})


def devolver_duracion(apps, schema_editor):
    planes = schema_editor.connection.database["planes"]
    planes.update_many({"duracion": {"$exists": True}}, [{"$set": {"duracion_meses": "$duracion"}}])


class Migration(migrations.Migration):

    dependencies = [
        ("planes", "0001_inicial"),
    ]

    operations = [
        migrations.AddField(
            model_name="plan",
            name="duracion",
            field=models.PositiveSmallIntegerField(default=1),
            preserve_default=False,
        ),
        migrations.AddField(
            model_name="plan",
            name="unidad_duracion",
            field=models.CharField(choices=[("dias", "Días"), ("meses", "Meses")], default="meses", max_length=5),
        ),
        migrations.AddField(
            model_name="plan",
            name="beneficios",
            field=models.JSONField(blank=True, default=list),
        ),
        migrations.AddField(
            model_name="plan",
            name="foto",
            field=models.CharField(blank=True, default="", max_length=60),
        ),
        migrations.RunPython(copiar_duracion, devolver_duracion),
        migrations.RemoveField(
            model_name="plan",
            name="duracion_meses",
        ),
    ]
