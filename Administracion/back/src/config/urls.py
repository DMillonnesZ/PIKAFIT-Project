"""Rutas raíz del back de Administración. Cada módulo se monta bajo /api/v1/."""
from django.contrib import admin
from django.urls import include, path

urlpatterns = [
    path("admin/", admin.site.urls),
    path("api/v1/auth/", include("cuenta.urls")),
    path("api/v1/", include("parametros.urls")),
    path("api/v1/", include("panel.urls")),
    path("api/v1/", include("personal.urls")),
    path("api/v1/", include("sedes.urls")),
    path("api/v1/", include("clinicas.urls")),
    path("api/v1/", include("planes.urls")),
    path("api/v1/", include("socios.urls")),
    path("api/v1/", include("maquinas.urls")),
    path("api/v1/", include("comunicados.urls")),
    path("api/v1/", include("reportes.urls")),
]

# Errores fuera de DRF (URL inexistente o fallo no controlado) con el mismo formato JSON de la API
handler404 = "core.excepciones.ruta_no_encontrada"
handler500 = "core.excepciones.error_interno"