from django.apps import AppConfig


class ComunicadosConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "comunicados"
    verbose_name = "Comunicados"
