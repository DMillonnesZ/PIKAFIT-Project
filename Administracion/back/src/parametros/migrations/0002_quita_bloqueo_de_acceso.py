"""
El bloqueo por intentos fallidos deja de ser un parámetro editable desde el panel: pasa a ser una regla de seguridad
fija del sistema (BLOQUEO_INTENTOS y BLOQUEO_MINUTOS del .env), igual en el panel y en la app del socio, junto con el
límite de solicitudes por IP. Se borran los valores que se hubieran guardado; la bitácora conserva su historial.
"""
from django.db import migrations

CLAVES = ("intentos_inicio_sesion", "bloqueo_inicio_sesion_minutos")


def borrar(apps, schema_editor):
    apps.get_model("parametros", "Parametro").objects.filter(clave__in=CLAVES).delete()


class Migration(migrations.Migration):

    dependencies = [
        ("parametros", "0001_initial"),
    ]

    operations = [
        migrations.RunPython(borrar, migrations.RunPython.noop),
    ]
