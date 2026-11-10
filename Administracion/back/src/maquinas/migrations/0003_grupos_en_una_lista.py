"""
Los grupos musculares de la máquina pasan a una sola lista (se marcan de 1 a 5 en el formulario): el principal y
los secundarios de la versión anterior se juntan, en ese orden.
"""
import django_mongodb_backend.fields
from django.db import migrations


def juntar_grupos(apps, schema_editor):
    Maquina = apps.get_model("maquinas", "Maquina")
    for maquina in Maquina.objects.all():
        grupos = [maquina.grupo_principal_id] if maquina.grupo_principal_id else []
        grupos += [pk for pk in maquina.grupos_secundarios_ids if pk not in grupos]
        maquina.grupos_ids = grupos[:5]
        maquina.save(update_fields=["grupos_ids"])


class Migration(migrations.Migration):

    dependencies = [
        ("maquinas", "0002_catalogo_y_impacto"),
    ]

    operations = [
        migrations.AddField(
            model_name="maquina",
            name="grupos_ids",
            field=django_mongodb_backend.fields.ArrayField(
                base_field=django_mongodb_backend.fields.ObjectIdField(), default=list, size=None
            ),
        ),
        migrations.RunPython(juntar_grupos, migrations.RunPython.noop),
        migrations.RemoveField(model_name="maquina", name="grupo_principal_id"),
        migrations.RemoveField(model_name="maquina", name="grupos_secundarios_ids"),
    ]
