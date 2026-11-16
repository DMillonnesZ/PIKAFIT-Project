from django.urls import path

from sedes.api.views import (
    ArchivoSedeView,
    EstadoSedeView,
    FotoSedeView,
    PrincipalSedeView,
    SedesView,
    SedeView,
    UbigeoView,
)

app_name = "sedes"

urlpatterns = [
    path("sedes", SedesView.as_view(), name="lista"),
    path("sedes/<str:identificador>", SedeView.as_view(), name="detalle"),
    path("sedes/<str:identificador>/estado", EstadoSedeView.as_view(), name="estado"),
    path("sedes/<str:identificador>/principal", PrincipalSedeView.as_view(), name="principal"),
    path("sedes/<str:identificador>/foto", FotoSedeView.as_view(), name="foto"),
    path("archivos/sedes/<str:nombre>", ArchivoSedeView.as_view(), name="archivo-foto"),
    path("ubigeo", UbigeoView.as_view(), name="ubigeo"),
]
