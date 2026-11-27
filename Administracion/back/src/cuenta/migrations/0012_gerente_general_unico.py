"""
Un solo gerente general. Hasta ahora el cargo salía de la sede: toda cuenta del gimnasio en la sede principal (o sin
sede) era gerencia general. Ahora el gerente se marca en su cuenta (gerente_general) y no guarda sede: la suya es la
principal vigente. Las demás cuentas del gimnasio son jefes de sede, también las de la sede principal.

Datos existentes: entre las cuentas que hoy son gerencia general queda como gerente la activa más antigua; las demás
pasan a jefes de la sede principal con el mismo alcance que tenía su sede.
"""
from django.db import migrations, models

ROL_GIMNASIO = "administrador_gimnasio"


def marcar_gerente(apps, schema_editor):
    Administrador = apps.get_model("cuenta", "Administrador")
    Sede = apps.get_model("sedes", "Sede")
    principal = Sede.objects.filter(principal=True, eliminada=False).first()
    principal_id = principal.pk if principal else None
    cuentas = Administrador.objects.filter(rol=ROL_GIMNASIO, eliminado=False).order_by("fecha_creacion")
    generales = [cuenta for cuenta in cuentas if cuenta.sede_id is None or cuenta.sede_id == principal_id]
    if not generales:
        return
    # Primero las activas; entre ellas, la más antigua
    gerente = min(generales, key=lambda cuenta: (not cuenta.activo, cuenta.fecha_creacion))
    for cuenta in generales:
        if cuenta.pk == gerente.pk:
            cuenta.gerente_general, cuenta.sede_id = True, None
        else:
            cuenta.gerente_general, cuenta.sede_id = False, principal_id
        cuenta.save(update_fields=["gerente_general", "sede_id"])


def desmarcar_gerente(apps, schema_editor):
    """Vuelta atrás: el gerente vuelve a guardar la sede principal (el cargo otra vez sale de la sede)."""
    Administrador = apps.get_model("cuenta", "Administrador")
    Sede = apps.get_model("sedes", "Sede")
    principal = Sede.objects.filter(principal=True, eliminada=False).first()
    for cuenta in Administrador.objects.filter(gerente_general=True):
        cuenta.sede_id = principal.pk if principal else None
        cuenta.save(update_fields=["sede_id"])


class Migration(migrations.Migration):

    dependencies = [
        ("cuenta", "0011_nombres_de_los_cargos"),
        ("sedes", "0002_validacion_contrato"),
    ]

    operations = [
        migrations.AddField(
            model_name="administrador",
            name="gerente_general",
            field=models.BooleanField(default=False),
        ),
        migrations.RunPython(marcar_gerente, desmarcar_gerente),
    ]
