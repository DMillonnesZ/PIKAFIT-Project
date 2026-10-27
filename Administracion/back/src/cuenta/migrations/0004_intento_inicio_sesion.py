import django_mongodb_backend.fields
from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('cuenta', '0003_codigo_recuperacion'),
    ]

    operations = [
        migrations.CreateModel(
            name='IntentoInicioSesion',
            fields=[
                ('id', django_mongodb_backend.fields.ObjectIdAutoField(auto_created=True, primary_key=True, serialize=False, verbose_name='ID')),
                ('correo', models.EmailField(max_length=254, unique=True)),
                ('fallidos', models.PositiveSmallIntegerField(default=0)),
                ('fecha_ultimo_fallo', models.DateTimeField(blank=True, null=True)),
                ('bloqueado_hasta', models.DateTimeField(blank=True, null=True)),
            ],
            options={
                'verbose_name': 'intento de inicio de sesión',
                'verbose_name_plural': 'intentos de inicio de sesión',
                'db_table': 'intentos_inicio_sesion',
            },
        ),
    ]
