from django.apps import AppConfig


class AsistenciasConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "asistencias"
    verbose_name = "Asistencias a la sede"
