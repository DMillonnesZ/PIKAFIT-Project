from django.urls import path

from clinicas.api.views import (
    ArchivoClinicaView,
    ClinicasView,
    ClinicaView,
    EstadoClinicaView,
    FotoClinicaView,
    HistorialClinicaView,
)

app_name = "clinicas"

urlpatterns = [
    path("clinicas", ClinicasView.as_view(), name="lista"),
    path("clinicas/<str:identificador>", ClinicaView.as_view(), name="detalle"),
    path("clinicas/<str:identificador>/estado", EstadoClinicaView.as_view(), name="estado"),
    path("clinicas/<str:identificador>/foto", FotoClinicaView.as_view(), name="foto"),
    path("clinicas/<str:identificador>/historial", HistorialClinicaView.as_view(), name="historial"),
    path("archivos/clinicas/<str:nombre>", ArchivoClinicaView.as_view(), name="archivo-foto"),
]
