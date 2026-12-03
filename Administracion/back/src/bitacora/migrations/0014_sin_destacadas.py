"""Las rutinas ya no se destacan: se quitan el tipo de evento y los registros que hubiera de ese tipo."""

from django.db import migrations, models


def borrar_destacadas(apps, schema_editor):
    apps.get_model("bitacora", "RegistroBitacora").objects.filter(tipo="destacado_rutina").delete()


class Migration(migrations.Migration):

    dependencies = [
        ("bitacora", "0013_tipos_rutinas"),
    ]

    operations = [
        migrations.RunPython(borrar_destacadas, migrations.RunPython.noop),
        migrations.AlterField(
            model_name="registrobitacora",
            name="tipo",
            field=models.CharField(
                choices=[
                    ("cambio_parametro", "Cambio de parámetro"),
                    ("alta_personal", "Alta de personal"),
                    ("cambio_rol", "Cambio de rol"),
                    ("cambio_datos_personal", "Cambio de datos del personal"),
                    ("desactivacion_cuenta", "Desactivación de cuenta"),
                    ("reactivacion_cuenta", "Reactivación de cuenta"),
                    ("eliminacion_cuenta", "Eliminación de cuenta"),
                    ("asignacion_sede", "Asignación de sede"),
                    ("asignacion_clinica", "Asignación de clínica"),
                    ("alta_sede", "Alta de sede"),
                    ("cambio_datos_sede", "Cambio de datos de sede"),
                    ("cambio_foto_sede", "Cambio de foto de sede"),
                    ("desactivacion_sede", "Desactivación de sede"),
                    ("reactivacion_sede", "Reactivación de sede"),
                    ("cambio_sede_principal", "Cambio de sede principal"),
                    ("eliminacion_sede", "Eliminación de sede"),
                    ("alta_clinica", "Alta de clínica"),
                    ("cambio_datos_clinica", "Cambio de datos de clínica"),
                    ("cambio_foto_clinica", "Cambio de foto de clínica"),
                    ("desactivacion_clinica", "Desactivación de clínica"),
                    ("reactivacion_clinica", "Reactivación de clínica"),
                    ("eliminacion_clinica", "Eliminación de clínica"),
                    ("alta_plan", "Alta de plan"),
                    ("cambio_datos_plan", "Cambio de datos de plan"),
                    ("desactivacion_plan", "Desactivación de plan"),
                    ("reactivacion_plan", "Reactivación de plan"),
                    ("eliminacion_plan", "Eliminación de plan"),
                    ("cambio_foto_plan", "Cambio de foto de plan"),
                    ("alta_socio", "Alta de socio"),
                    ("cambio_datos_socio", "Cambio de datos de socio"),
                    ("renovacion_membresia", "Renovación de membresía"),
                    ("desactivacion_socio", "Desactivación de socio"),
                    ("reactivacion_socio", "Reactivación de socio"),
                    ("envio_codigo_socio", "Envío de código de activación al socio"),
                    ("alta_maquina", "Alta de máquina"),
                    ("cambio_datos_maquina", "Cambio de datos de máquina"),
                    ("cambio_estado_maquina", "Cambio de estado de máquina"),
                    ("cambio_foto_maquina", "Cambio de foto de máquina"),
                    ("eliminacion_maquina", "Eliminación de máquina"),
                    ("alta_opcion_maquina", "Alta de opción de máquina"),
                    ("cambio_opcion_maquina", "Cambio de opción de máquina"),
                    ("eliminacion_opcion_maquina", "Eliminación de opción de máquina"),
                    ("alta_rutina", "Alta de rutina"),
                    ("cambio_rutina", "Cambio de rutina"),
                    ("cambio_medio_rutina", "Cambio de GIF o video de rutina"),
                    ("eliminacion_rutina", "Eliminación de rutina"),
                    ("alta_comunicado", "Alta de comunicado"),
                    ("cambio_comunicado", "Cambio de comunicado"),
                    ("publicacion_comunicado", "Publicación de comunicado"),
                    ("archivo_comunicado", "Archivo de comunicado"),
                    ("eliminacion_comunicado", "Eliminación de comunicado"),
                    ("descarga_reporte", "Descarga de reporte"),
                    ("reenvio_activacion", "Reenvío del código de activación"),
                    ("activacion_cuenta", "Activación de cuenta"),
                ],
                max_length=40,
            ),
        ),
    ]
