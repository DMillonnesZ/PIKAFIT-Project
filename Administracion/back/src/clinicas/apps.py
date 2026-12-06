from django.apps import AppConfig


class ClinicasConfig(AppConfig):
    default_auto_field = "django_mongodb_backend.fields.ObjectIdAutoField"
    name = "clinicas"
    verbose_name = "Clínicas afiliadas"
