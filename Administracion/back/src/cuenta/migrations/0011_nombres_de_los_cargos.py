"""
Nuevos nombres visibles de los roles: Personal del gimnasio, Jefe de clínica y Recepcionista.
Los valores guardados no cambian; el cargo visible del gimnasio (gerente o jefe de sede) se calcula por su sede.
"""

from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ("cuenta", "0010_intentos_por_correo_e_ip"),
    ]

    operations = [
        migrations.AlterField(
            model_name="administrador",
            name="rol",
            field=models.CharField(
                choices=[
                    ("administrador_gimnasio", "Personal del gimnasio"),
                    ("administrador_clinica", "Jefe de clínica"),
                    ("recepcionista_clinica", "Recepcionista"),
                ],
                max_length=30,
            ),
        ),
    ]
