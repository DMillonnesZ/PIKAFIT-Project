from django.apps import AppConfig


class SedesConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "sedes"
    verbose_name = "Sedes del gimnasio"
