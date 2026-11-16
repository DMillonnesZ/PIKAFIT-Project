from django.urls import path

from personal.api.views import CodigoActivacionView, EstadoPersonalView, MiembroPersonalView, PersonalView

app_name = "personal"

urlpatterns = [
    path("personal", PersonalView.as_view(), name="lista"),
    path("personal/<str:identificador>", MiembroPersonalView.as_view(), name="detalle"),
    path("personal/<str:identificador>/estado", EstadoPersonalView.as_view(), name="estado"),
    path("personal/<str:identificador>/codigo-activacion", CodigoActivacionView.as_view(), name="codigo-activacion"),
]
