from django.urls import path

from rutinas.api.views import (
    ArchivoRutinaView,
    ClasificacionView,
    DestacadaRutinaView,
    GenerarMedioView,
    GenerarPortadaView,
    MaquinasRutinaView,
    MedioEjercicioView,
    PortadaRutinaView,
    ResumenRutinasView,
    RutinasView,
    RutinaView,
)

app_name = "rutinas"

urlpatterns = [
    path("rutinas", RutinasView.as_view(), name="lista"),
    # Antes de rutinas/<identificador>
    path("rutinas/resumen", ResumenRutinasView.as_view(), name="resumen"),
    path("rutinas/maquinas", MaquinasRutinaView.as_view(), name="maquinas"),
    path("rutinas/clasificacion", ClasificacionView.as_view(), name="clasificacion"),
    path("rutinas/<str:identificador>", RutinaView.as_view(), name="detalle"),
    path("rutinas/<str:identificador>/destacada", DestacadaRutinaView.as_view(), name="destacada"),
    path("rutinas/<str:identificador>/portada", PortadaRutinaView.as_view(), name="portada"),
    path("rutinas/<str:identificador>/portada/ia", GenerarPortadaView.as_view(), name="portada-ia"),
    path("rutinas/<str:identificador>/ejercicios/<str:clave>/medio", MedioEjercicioView.as_view(), name="medio"),
    path("rutinas/<str:identificador>/ejercicios/<str:clave>/medio/ia", GenerarMedioView.as_view(), name="medio-ia"),
    path("archivos/rutinas/<str:nombre>", ArchivoRutinaView.as_view(), name="archivo-medio"),
]
