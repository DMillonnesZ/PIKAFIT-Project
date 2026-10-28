import django_mongodb_backend.fields
from django.db import migrations, models


class Migration(migrations.Migration):

    initial = True

    dependencies = []

    operations = [
        migrations.CreateModel(
            name='Parametro',
            fields=[
                ('id', django_mongodb_backend.fields.ObjectIdAutoField(auto_created=True, primary_key=True, serialize=False, verbose_name='ID')),
                ('clave', models.CharField(max_length=60, unique=True)),
                ('valor', models.PositiveIntegerField()),
                ('fecha_actualizacion', models.DateTimeField()),
                ('actualizado_por', models.CharField(max_length=15)),
            ],
            options={
                'verbose_name': 'parámetro',
                'verbose_name_plural': 'parámetros',
                'db_table': 'parametros',
            },
        ),
    ]
