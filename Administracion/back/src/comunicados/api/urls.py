from django.urls import path

from comunicados.api.views import (
    ArchivarComunicadoView,
    ArchivoComunicadoView,
    ComunicadosView,
    ComunicadoView,
    DuplicarComunicadoView,
    FotoComunicadoView,
    HistorialComunicadoView,
    PublicarComunicadoView,
    ResumenComunicadosView,
)

app_name = "comunicados"

urlpatterns = [
    path("comunicados", ComunicadosView.as_view(), name="lista"),
    path("comunicados/resumen", ResumenComunicadosView.as_view(), name="resumen"),  # antes de <identificador>
    path("comunicados/<str:identificador>", ComunicadoView.as_view(), name="detalle"),
    path("comunicados/<str:identificador>/publicar", PublicarComunicadoView.as_view(), name="publicar"),
    path("comunicados/<str:identificador>/archivar", ArchivarComunicadoView.as_view(), name="archivar"),
    path("comunicados/<str:identificador>/duplicar", DuplicarComunicadoView.as_view(), name="duplicar"),
    path("comunicados/<str:identificador>/foto", FotoComunicadoView.as_view(), name="foto"),
    path("comunicados/<str:identificador>/historial", HistorialComunicadoView.as_view(), name="historial"),
    path("archivos/comunicados/<str:nombre>", ArchivoComunicadoView.as_view(), name="archivo-foto"),
]
