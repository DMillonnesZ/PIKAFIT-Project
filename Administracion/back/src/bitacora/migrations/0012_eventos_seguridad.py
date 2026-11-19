"""
Eventos de seguridad del panel y de la app del socio (colección eventos_seguridad). Valida su contrato en la base
(bitacora/persistencia/esquemas.py) y deja que MongoDB los borre solos a los 90 días (DIAS_EVENTOS_SEGURIDAD). Para
cambiar ese plazo: cambiar la constante y crear una migración que actualice el índice (collMod).
"""

import django.utils.timezone
import django_mongodb_backend.fields
from django.db import migrations, models

from bitacora.persistencia.esquemas import ESQUEMAS
from core import caducidad, validacion


class Migration(migrations.Migration):

    dependencies = [
        ("bitacora", "0011_indices_consultas"),
    ]

    operations = [
        migrations.CreateModel(
            name="EventoSeguridad",
            fields=[
                ("id", django_mongodb_backend.fields.ObjectIdAutoField(auto_created=True, primary_key=True,
                                                                       serialize=False, verbose_name="ID")),
                ("fecha", models.DateTimeField(default=django.utils.timezone.now)),
                ("origen", models.CharField(choices=[("panel", "Panel de administración"), ("app", "App del socio")],
                                            max_length=10)),
                ("tipo", models.CharField(choices=[("bloqueo_correo_ip", "Correo bloqueado desde una IP"),
                                                   ("bloqueo_correo", "Correo bloqueado en todas las IP"),
                                                   ("limite_solicitudes", "Límite de solicitudes por IP superado")],
                                          max_length=30)),
                ("ip", models.CharField(max_length=45)),
                ("correo", models.CharField(blank=True, max_length=254)),
                ("zona", models.CharField(blank=True, max_length=30)),
                ("id_solicitud", models.CharField(blank=True, max_length=20)),
            ],
            options={
                "verbose_name": "evento de seguridad",
                "verbose_name_plural": "eventos de seguridad",
                "db_table": "eventos_seguridad",
                "ordering": ["-fecha"],
            },
        ),
        validacion.operacion(ESQUEMAS),
        caducidad.operacion("eventos_seguridad", "fecha", "evento_seguridad_caduca",
                            segundos=90 * 24 * 3600),
    ]
