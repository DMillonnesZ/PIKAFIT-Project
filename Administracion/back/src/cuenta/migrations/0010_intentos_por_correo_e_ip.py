"""
Intentos fallidos por correo + IP y por correo en todas las IP (ver IntentoInicioSesion). Los registros anteriores
(solo por correo) se borran: son temporales y lo peor que pasa es que se levante un bloqueo en curso. MongoDB borra
solos los registros vencidos con el índice TTL sobre "expira".
"""

from django.db import migrations, models

from core import caducidad


def borrar_registros_anteriores(apps, schema_editor):
    apps.get_model("cuenta", "IntentoInicioSesion").objects.all().delete()


class Migration(migrations.Migration):

    dependencies = [
        ("cuenta", "0009_indices_consultas"),
    ]

    operations = [
        migrations.RunPython(borrar_registros_anteriores, migrations.RunPython.noop),
        migrations.AlterField(
            model_name="intentoiniciosesion",
            name="correo",
            field=models.EmailField(max_length=254),
        ),
        migrations.AddField(
            model_name="intentoiniciosesion",
            name="ip",
            field=models.CharField(blank=True, max_length=45),
        ),
        migrations.AddField(
            model_name="intentoiniciosesion",
            name="expira",
            field=models.DateTimeField(default=None),
            preserve_default=False,
        ),
        migrations.AddConstraint(
            model_name="intentoiniciosesion",
            constraint=models.UniqueConstraint(fields=("correo", "ip"), name="intento_correo_ip"),
        ),
        caducidad.operacion("intentos_inicio_sesion", "expira", "intento_caduca"),
    ]
