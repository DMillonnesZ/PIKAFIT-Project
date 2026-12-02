"""Rutas raíz del back de Administración. Cada módulo se monta bajo /api/v1/."""
from django.conf import settings
from django.contrib import admin
from django.urls import include, path

urlpatterns = [
    path("admin/", admin.site.urls),
    path("api/v1/auth/", include("cuenta.api.urls")),
    path("api/v1/", include("parametros.api.urls")),
    path("api/v1/", include("panel.api.urls")),
    path("api/v1/", include("personal.api.urls")),
    path("api/v1/", include("sedes.api.urls")),
    path("api/v1/", include("clinicas.api.urls")),
    path("api/v1/", include("planes.api.urls")),
    path("api/v1/", include("socios.api.urls")),
    path("api/v1/", include("maquinas.api.urls")),
    path("api/v1/", include("rutinas.api.urls")),
    path("api/v1/", include("comunicados.api.urls")),
    path("api/v1/", include("reportes.api.urls")),
    path("api/v1/", include("asistencias.api.urls")),
]

# Swagger del panel: solo en local (settings.DOCS_API)
if settings.DOCS_API:
    from drf_spectacular.views import SpectacularAPIView, SpectacularSwaggerView

    import cuenta.api.documentacion  # noqa: F401  (registra el Bearer del panel en Swagger)

    urlpatterns += [
        path("api/v1/esquema", SpectacularAPIView.as_view(), name="esquema"),
        path("api/v1/docs", SpectacularSwaggerView.as_view(url_name="esquema"), name="docs"),
    ]

# Errores fuera de DRF (URL inexistente o fallo no controlado) con el mismo formato JSON de la API
handler404 = "core.excepciones.ruta_no_encontrada"
handler500 = "core.excepciones.error_interno"