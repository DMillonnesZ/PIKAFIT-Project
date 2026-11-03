from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('cuenta', '0004_intento_inicio_sesion'),
    ]

    operations = [
        migrations.AddField(
            model_name='administrador',
            name='dni',
            field=models.CharField(blank=True, default='', max_length=8),
        ),
    ]
