from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('bitacora', '0001_initial'),
    ]

    operations = [
        migrations.AlterField(
            model_name='registrobitacora',
            name='tipo',
            field=models.CharField(choices=[('cambio_parametro', 'Cambio de parámetro'), ('alta_personal', 'Alta de personal'), ('cambio_rol', 'Cambio de rol'), ('cambio_datos_personal', 'Cambio de datos del personal'), ('desactivacion_cuenta', 'Desactivación de cuenta'), ('reactivacion_cuenta', 'Reactivación de cuenta'), ('reenvio_activacion', 'Reenvío del código de activación'), ('activacion_cuenta', 'Activación de cuenta')], max_length=40),
        ),
    ]
