"""Capa HTTP del módulo panel: arma el resumen de Inicio con services y responde."""
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.aplicacion.alcance import es_general
from cuenta.api.permisos import EsAdministradorGimnasio

from panel.aplicacion import services
from panel.api.serializers import ActividadSerializer


class ResumenPanelView(APIView):
    """
    GET /api/v1/panel/resumen   Bloques de la pantalla de Inicio con los datos del gimnasio.
    Solo el administrador del gimnasio: el personal de clínica recibe 403.
    """

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]

    @extend_schema(
        summary='Bloques de la pantalla de Inicio con los datos del gimnasio.',
        responses={200: ActividadSerializer(many=True)},
    )
    def get(self, request):
        datos = services.resumen(general=es_general(request.user), sede_id=request.user.sede_id)
        datos["actividad_reciente"] = ActividadSerializer(datos["actividad_reciente"], many=True).data
        return Response(datos, status=status.HTTP_200_OK)
