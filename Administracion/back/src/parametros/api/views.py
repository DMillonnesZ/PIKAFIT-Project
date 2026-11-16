"""Capa HTTP del módulo parametros: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from rest_framework import status
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.api.permisos import EsAdministradorGeneral

from parametros.aplicacion import services
from parametros.api.serializers import (
    ActualizarParametroSerializer,
    ActualizarParametrosSerializer,
    ParametroSerializer,
)


class ParametrosView(APIView):
    """
    GET   /api/v1/parametros   Lista los parámetros con su valor vigente y su grupo.
    PATCH /api/v1/parametros   Guarda varios a la vez, todo o nada (el "Guardar" de una sección).
    Solo la administración general del gimnasio.
    """

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]

    def get(self, request):
        return Response(ParametroSerializer(services.listar_parametros(), many=True).data, status=status.HTTP_200_OK)

    def patch(self, request):
        serializer = ActualizarParametrosSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        datos = cast(dict[str, Any], serializer.validated_data)
        parametros = services.actualizar_parametros(datos["valores"], request.user)
        return Response(ParametroSerializer(parametros, many=True).data, status=status.HTTP_200_OK)


class ParametroView(APIView):
    """PATCH /api/v1/parametros/<clave>   Cambia el valor de un parámetro dentro de su rango (solo administrador del gimnasio)."""

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]

    def patch(self, request, clave):
        definicion = services.obtener_definicion(clave)  # clave inexistente: 404 antes de revisar el cuerpo
        serializer = ActualizarParametroSerializer(data=request.data, definicion=definicion)
        serializer.is_valid(raise_exception=True)
        # cast: DRF no declara el tipo de validated_data y el editor lo marca como error aunque funciona
        datos = cast(dict[str, Any], serializer.validated_data)
        parametro = services.actualizar_parametro(clave, datos["valor"], request.user)
        return Response(ParametroSerializer(parametro).data, status=status.HTTP_200_OK)
