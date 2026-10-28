from django.apps import AppConfig


class ParametrosConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "parametros"
    verbose_name = "Parámetros del sistema"
