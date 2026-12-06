"""
Corrige cuentas de clínica que quedaron activas apuntando a una clínica que ya no existe o fue eliminada (datos
anteriores a la regla que impide eliminar una clínica con personal). Se desactivan: sin clínica no tienen dónde
trabajar. El administrador puede reasignarlas a otra clínica y reactivarlas desde Personal.
"""
from django.db import migrations


def desactivar_sin_clinica(apps, schema_editor):
    Administrador = apps.get_model("cuenta", "Administrador")
    Clinica = apps.get_model("clinicas", "Clinica")
    vigentes = set(Clinica.objects.filter(eliminada=False).values_list("id", flat=True))
    for cuenta in Administrador.objects.filter(eliminado=False, activo=True).exclude(rol="administrador_gimnasio"):
        if cuenta.clinica_id not in vigentes:
            cuenta.activo = False
            cuenta.save(update_fields=["activo"])


class Migration(migrations.Migration):

    dependencies = [
        ("cuenta", "0007_administrador_sede"),
        ("clinicas", "0001_inicial"),
    ]

    operations = [
        migrations.RunPython(desactivar_sin_clinica, migrations.RunPython.noop),
    ]
