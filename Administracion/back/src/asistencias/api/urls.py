from django.urls import path

from asistencias.api.views import AsistenciasSocioView, AsistenciasView, MovimientosView

app_name = "asistencias"

urlpatterns = [
    path("asistencias", AsistenciasView.as_view(), name="lista"),
    path("asistencias/movimientos", MovimientosView.as_view(), name="movimientos"),
    path("socios/<str:identificador>/asistencias", AsistenciasSocioView.as_view(), name="socio"),
]
