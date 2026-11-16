from django.urls import path

from socios.api.views import (
    CodigoActivacionSocioView,
    EstadoSocioView,
    MembresiasSocioView,
    ResumenSociosView,
    SociosView,
    SocioView,
)

app_name = "socios"

urlpatterns = [
    path("socios", SociosView.as_view(), name="lista"),
    path("socios/resumen", ResumenSociosView.as_view(), name="resumen"),  # antes de socios/<identificador>
    path("socios/<str:identificador>", SocioView.as_view(), name="detalle"),
    path("socios/<str:identificador>/estado", EstadoSocioView.as_view(), name="estado"),
    path("socios/<str:identificador>/membresias", MembresiasSocioView.as_view(), name="membresias"),
    path("socios/<str:identificador>/codigo-activacion", CodigoActivacionSocioView.as_view(),
         name="codigo_activacion"),
]
