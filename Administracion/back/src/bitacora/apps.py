from django.apps import AppConfig


class BitacoraConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "bitacora"
    verbose_name = "Bitácora de auditoría"
