from django.apps import AppConfig


class MaquinasConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "maquinas"
    verbose_name = "Máquinas"
