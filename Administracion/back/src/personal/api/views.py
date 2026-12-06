"""Capa HTTP del módulo personal: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.aplicacion.alcance import es_general
from cuenta.api.permisos import EsGerenciaGeneral, LecturaGimnasioEscrituraGerencia

from personal.aplicacion import services
from personal.api.serializers import (
    CambiarEstadoSerializer,
    CrearPersonalSerializer,
    EditarPersonalSerializer,
    PersonalSerializer,
)

MENSAJE_REENVIO = "Enviamos un nuevo código de activación al correo de la cuenta."


def _salida(cuentas, many=False, solo_lectura=False):
    """Serializa con el nombre de su sede o clínica y su cargo (cada colección en una sola consulta)."""
    contexto = {**services.referencias(), "solo_lectura": solo_lectura}
    return PersonalSerializer(cuentas, many=many, context=contexto).data


def _validar(serializer_class, request) -> dict[str, Any]:
    serializer = serializer_class(data=request.data)
    serializer.is_valid(raise_exception=True)
    # cast: DRF no declara el tipo de validated_data y el editor lo marca como error aunque funciona
    return dict(cast(dict[str, Any], serializer.validated_data))


class PersonalView(APIView):
    """
    GET  /api/v1/personal   Gerencia, jefes de sede y jefes de clínica (un jefe de sede solo consulta a los jefes).
    POST /api/v1/personal   Registra una cuenta y envía su código de activación (HU-007), solo la gerencia general.
    Los recepcionistas no están aquí: los gestiona el jefe de cada clínica.
    """

    permission_classes = [IsAuthenticated, LecturaGimnasioEscrituraGerencia]

    @extend_schema(summary='Gerencia, jefes de sede y jefes de clínica (un jefe de sede solo consulta a los jefes).',
                   responses={200: PersonalSerializer})
    def get(self, request):
        cuentas = services.listar(request.user)
        return Response(_salida(cuentas, many=True, solo_lectura=not es_general(request.user)),
                        status=status.HTTP_200_OK)

    @extend_schema(
        summary='Registra una cuenta y envía su código de activación (HU-007).',
        request=CrearPersonalSerializer,
        responses={201: PersonalSerializer},
    )
    def post(self, request):
        cuenta = services.crear(_validar(CrearPersonalSerializer, request), request.user)
        return Response(_salida(cuenta), status=status.HTTP_201_CREATED)


class MiembroPersonalView(APIView):
    """
    PATCH  /api/v1/personal/<identificador>   Cambia datos o cargo (HU-005).
    DELETE /api/v1/personal/<identificador>   La quita de la lista y le impide entrar; el historial se conserva.
    Solo la gerencia general del gimnasio.
    """

    permission_classes = [IsAuthenticated, EsGerenciaGeneral]

    @extend_schema(
        summary='Cambia datos o cargo (HU-005).',
        request=EditarPersonalSerializer,
        responses={200: PersonalSerializer},
    )
    def patch(self, request, identificador):
        cuenta = services.editar(identificador, _validar(EditarPersonalSerializer, request), request.user)
        return Response(_salida(cuenta), status=status.HTTP_200_OK)

    @extend_schema(summary='La quita de la lista y le impide entrar; el historial se conserva.', responses={204: None})
    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class EstadoPersonalView(APIView):
    """PATCH /api/v1/personal/<identificador>/estado   Activa o desactiva la cuenta (nunca se elimina)."""

    permission_classes = [IsAuthenticated, EsGerenciaGeneral]

    @extend_schema(
        summary='Activa o desactiva la cuenta (nunca se elimina).',
        request=CambiarEstadoSerializer,
        responses={200: PersonalSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoSerializer, request)
        cuenta = services.cambiar_estado(identificador, datos["activo"], request.user)
        return Response(_salida(cuenta), status=status.HTTP_200_OK)


class CodigoActivacionView(APIView):
    """POST /api/v1/personal/<identificador>/codigo-activacion   Reenvía el código a una cuenta pendiente."""

    permission_classes = [IsAuthenticated, EsGerenciaGeneral]

    @extend_schema(
        summary='Reenvía el código a una cuenta pendiente.',
        request=None,
        responses={202: OpenApiTypes.OBJECT},
    )
    def post(self, request, identificador):
        tiempos = services.reenviar_activacion(identificador, request.user)
        return Response({"mensaje": MENSAJE_REENVIO, **tiempos}, status=status.HTTP_202_ACCEPTED)
