from django.urls import path

from maquinas.api.views import (
    ArchivoMaquinaView,
    CatalogoMaquinasView,
    EstadoMaquinaView,
    FotoMaquinaView,
    HistorialMaquinaView,
    MaquinasView,
    MaquinaView,
    OpcionMaquinaView,
    QrMaquinaView,
    ResumenMaquinasView,
)

app_name = "maquinas"

urlpatterns = [
    path("maquinas", MaquinasView.as_view(), name="lista"),
    path("maquinas/resumen", ResumenMaquinasView.as_view(), name="resumen"),  # antes de maquinas/<identificador>
    path("maquinas/catalogo", CatalogoMaquinasView.as_view(), name="catalogo"),
    path("maquinas/catalogo/<str:identificador>", OpcionMaquinaView.as_view(), name="opcion"),
    path("maquinas/<str:identificador>", MaquinaView.as_view(), name="detalle"),
    path("maquinas/<str:identificador>/estado", EstadoMaquinaView.as_view(), name="estado"),
    path("maquinas/<str:identificador>/foto", FotoMaquinaView.as_view(), name="foto"),
    path("maquinas/<str:identificador>/qr", QrMaquinaView.as_view(), name="qr"),
    path("maquinas/<str:identificador>/historial", HistorialMaquinaView.as_view(), name="historial"),
    path("archivos/maquinas/<str:nombre>", ArchivoMaquinaView.as_view(), name="archivo-foto"),
]
