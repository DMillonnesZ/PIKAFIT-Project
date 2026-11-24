from django.urls import path

from planes.api.views import (
    ArchivoPlanView,
    EstadoPlanView,
    FotoPlanView,
    IconoPlanView,
    HistorialPlanView,
    PlanesView,
    PlanView,
    ResumenPlanesView,
    SuscripcionesPlanView,
)

app_name = "planes"

urlpatterns = [
    path("planes", PlanesView.as_view(), name="lista"),
    path("planes/resumen", ResumenPlanesView.as_view(), name="resumen"),  # antes de planes/<identificador>
    path("planes/<str:identificador>", PlanView.as_view(), name="detalle"),
    path("planes/<str:identificador>/estado", EstadoPlanView.as_view(), name="estado"),
    path("planes/<str:identificador>/foto", FotoPlanView.as_view(), name="foto"),
    path("planes/<str:identificador>/icono", IconoPlanView.as_view(), name="icono"),
    path("planes/<str:identificador>/suscripciones", SuscripcionesPlanView.as_view(), name="suscripciones"),
    path("planes/<str:identificador>/historial", HistorialPlanView.as_view(), name="historial"),
    path("archivos/planes/<str:nombre>", ArchivoPlanView.as_view(), name="archivo-foto"),
]
