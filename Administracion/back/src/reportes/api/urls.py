from django.urls import path

from reportes.api.views import ArchivoReporteView, DatosReporteView, DescargasView, OpcionesReportesView

app_name = "reportes"

urlpatterns = [
    path("reportes/opciones", OpcionesReportesView.as_view(), name="opciones"),
    path("reportes/descargas", DescargasView.as_view(), name="descargas"),  # antes de reportes/<tipo>
    path("reportes/descargas/<str:identificador>/archivo", ArchivoReporteView.as_view(), name="archivo"),
    path("reportes/<str:tipo>", DatosReporteView.as_view(), name="datos"),
]
