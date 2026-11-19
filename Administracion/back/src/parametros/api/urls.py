from django.urls import path

from parametros.api.views import ParametroView, ParametrosView

app_name = "parametros"

urlpatterns = [
    path("parametros", ParametrosView.as_view(), name="lista"),
    path("parametros/<slug:clave>", ParametroView.as_view(), name="detalle"),
]
