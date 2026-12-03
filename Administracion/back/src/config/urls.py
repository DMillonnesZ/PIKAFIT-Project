"""Rutas raíz del back de Administración. Cada módulo declara las suyas en <módulo>/api/urls.py y se monta aquí."""
from django.conf import settings
from django.contrib import admin
from django.urls import include, path

API = "api/v1/"

# Módulos montados directamente bajo /api/v1/ (la cuenta va aparte, bajo /api/v1/auth/)
MODULOS = (
    "parametros", "panel", "personal", "sedes", "clinicas", "planes", "socios", "maquinas", "rutinas",
    "comunicados", "reportes", "asistencias",
)

urlpatterns = [
    path(f"{API}auth/", include("cuenta.api.urls")),
    *(path(API, include(f"{modulo}.api.urls")) for modulo in MODULOS),
]

# Solo en local (settings.DOCS_API): Swagger del panel y el admin de Django (el panel no lo usa; en el servidor no
# se expone su inicio de sesión)
if settings.DOCS_API:
    from drf_spectacular.views import SpectacularAPIView, SpectacularSwaggerView

    import cuenta.api.documentacion  # noqa: F401  (registra el Bearer del panel en Swagger)

    urlpatterns += [
        path(f"{API}esquema", SpectacularAPIView.as_view(), name="esquema"),
        path(f"{API}docs", SpectacularSwaggerView.as_view(url_name="esquema"), name="docs"),
        path("admin/", admin.site.urls),
    ]

# Errores fuera de DRF (URL inexistente o fallo no controlado) con el mismo formato JSON de la API
handler404 = "core.excepciones.ruta_no_encontrada"
handler500 = "core.excepciones.error_interno"
