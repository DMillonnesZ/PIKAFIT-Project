import django.utils.timezone
import django_mongodb_backend.fields
from django.db import migrations, models


class Migration(migrations.Migration):

    initial = True

    dependencies = []

    operations = [
        migrations.CreateModel(
            name='RegistroBitacora',
            fields=[
                ('id', django_mongodb_backend.fields.ObjectIdAutoField(auto_created=True, primary_key=True, serialize=False, verbose_name='ID')),
                ('fecha', models.DateTimeField(default=django.utils.timezone.now)),
                ('tipo', models.CharField(choices=[('cambio_parametro', 'Cambio de parámetro')], max_length=40)),
                ('realizado_por', models.CharField(max_length=15)),
                ('realizado_por_nombre', models.CharField(max_length=170)),
                ('afectado', models.CharField(max_length=100)),
                ('valor_anterior', models.CharField(blank=True, max_length=200)),
                ('valor_nuevo', models.CharField(max_length=200)),
                ('id_solicitud', models.CharField(blank=True, max_length=20)),
            ],
            options={
                'verbose_name': 'registro de bitácora',
                'verbose_name_plural': 'registros de bitácora',
                'db_table': 'bitacora',
                'ordering': ['-fecha'],
            },
        ),
    ]
