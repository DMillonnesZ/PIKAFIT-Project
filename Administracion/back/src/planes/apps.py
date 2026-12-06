from django.apps import AppConfig


class PlanesConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "planes"
    verbose_name = "Catálogo de planes"
