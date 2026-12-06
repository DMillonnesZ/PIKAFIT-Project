from django.apps import AppConfig


class RutinasConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "rutinas"
    verbose_name = "Rutinas"
