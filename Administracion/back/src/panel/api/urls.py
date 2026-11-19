from django.urls import path

from panel.api.views import ResumenPanelView

app_name = "panel"

urlpatterns = [
    path("panel/resumen", ResumenPanelView.as_view(), name="resumen"),
]
