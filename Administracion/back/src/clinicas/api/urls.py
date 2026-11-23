from django.urls import path

from clinicas.api.views import (
    ArchivoClinicaView,
    ClinicasView,
    ClinicaView,
    EstadoClinicaView,
    FotoClinicaView,
    HistorialClinicaView,
)

from clinicas.api.views_clinica import (
    AtencionesView,
    AtencionView,
    CodigoRecepcionistaView,
    EstadoRecepcionistaView,
    MiClinicaView,
    PanelClinicaView,
    PendientesView,
    QrAtencionView,
    RecepcionistasView,
    RecepcionistaView,
    ResumenClinicaView,
    SociosAtendidosView,
    VisitasSocioView,
)

app_name = "clinicas"

urlpatterns = [
    path("clinicas", ClinicasView.as_view(), name="lista"),
    path("clinicas/<str:identificador>", ClinicaView.as_view(), name="detalle"),
    path("clinicas/<str:identificador>/estado", EstadoClinicaView.as_view(), name="estado"),
    path("clinicas/<str:identificador>/foto", FotoClinicaView.as_view(), name="foto"),
    path("clinicas/<str:identificador>/historial", HistorialClinicaView.as_view(), name="historial"),
    path("archivos/clinicas/<str:nombre>", ArchivoClinicaView.as_view(), name="archivo-foto"),
    # Personal de la clínica: siempre su propia clínica
    path("clinica", MiClinicaView.as_view(), name="mi-clinica"),
    path("clinica/resumen", ResumenClinicaView.as_view(), name="mi-resumen"),
    path("clinica/panel", PanelClinicaView.as_view(), name="mi-panel"),
    path("clinica/socios", SociosAtendidosView.as_view(), name="socios-atendidos"),
    path("clinica/socios/<str:identificador>", VisitasSocioView.as_view(), name="visitas-socio"),
    path("clinica/atenciones", AtencionesView.as_view(), name="atenciones"),
    path("clinica/atenciones/pendientes", PendientesView.as_view(), name="pendientes"),  # antes de <codigo>
    path("clinica/atenciones/<str:codigo>", AtencionView.as_view(), name="atencion"),
    path("clinica/atenciones/<str:codigo>/qr", QrAtencionView.as_view(), name="atencion-qr"),
    path("clinica/recepcionistas", RecepcionistasView.as_view(), name="recepcionistas"),
    path("clinica/recepcionistas/<str:identificador>", RecepcionistaView.as_view(), name="recepcionista"),
    path("clinica/recepcionistas/<str:identificador>/estado", EstadoRecepcionistaView.as_view(),
         name="recepcionista-estado"),
    path("clinica/recepcionistas/<str:identificador>/codigo-activacion", CodigoRecepcionistaView.as_view(),
         name="recepcionista-codigo"),
]
