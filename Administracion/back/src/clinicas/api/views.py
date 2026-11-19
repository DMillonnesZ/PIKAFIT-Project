"""Capa HTTP del módulo clínicas: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from django.http import FileResponse
from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.exceptions import NotFound
from rest_framework.parsers import MultiPartParser
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.aplicacion.alcance import es_general
from cuenta.api.permisos import EsAdministradorGeneral, EsAdministradorGimnasio
from sedes.persistencia import archivos

from clinicas.aplicacion import services
from clinicas.dominio.constantes import CARPETA_FOTOS
from clinicas.api.serializers import (
    CambiarEstadoClinicaSerializer,
    ClinicaSerializer,
    CrearClinicaSerializer,
    EditarClinicaSerializer,
    EventoHistorialSerializer,
    FotoClinicaSerializer,
)


def _validar(serializer_class, request) -> dict[str, Any]:
    serializer = serializer_class(data=request.data)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _respuesta(request, clinicas, many=False, estado=status.HTTP_200_OK):
    """Serializa una o varias clínicas. El personal asignado solo va para la administración general."""
    lista = clinicas if many else [clinicas]
    contexto: dict[str, Any] = {"request": request}
    if es_general(request.user):
        contexto["personal"] = services.personal_por_clinica(lista)
    return Response(ClinicaSerializer(clinicas, many=many, context=contexto).data, status=estado)


class _LecturaGimnasioEscrituraGeneral(APIView):
    """Todo administrador del gimnasio consulta; solo la administración general modifica."""

    def get_permissions(self):
        if self.request.method == "GET":
            return [IsAuthenticated(), EsAdministradorGimnasio()]
        return [IsAuthenticated(), EsAdministradorGeneral()]


class _General(APIView):
    permission_classes = [IsAuthenticated, EsAdministradorGeneral]


class ClinicasView(_LecturaGimnasioEscrituraGeneral):
    """
    GET  /api/v1/clinicas   Clínicas afiliadas (activas e inactivas), por nombre.
    POST /api/v1/clinicas   Registra una clínica (solo general).
    """

    @extend_schema(summary='Clínicas afiliadas (activas e inactivas), por nombre.', responses={200: ClinicaSerializer})
    def get(self, request):
        return _respuesta(request, services.listar(), many=True)

    @extend_schema(
        summary='Registra una clínica (solo general).',
        request=CrearClinicaSerializer,
        responses={201: ClinicaSerializer},
    )
    def post(self, request):
        clinica = services.crear(_validar(CrearClinicaSerializer, request), request.user)
        return _respuesta(request, clinica, estado=status.HTTP_201_CREATED)


class ClinicaView(_LecturaGimnasioEscrituraGeneral):
    """
    GET    /api/v1/clinicas/<identificador>   Detalle.
    PATCH  /api/v1/clinicas/<identificador>   Cambia datos, horario o guía (solo general).
    DELETE /api/v1/clinicas/<identificador>   La quita de la lista si fue un registro por error (solo general).
    """

    @extend_schema(summary='Detalle.', responses={200: ClinicaSerializer})
    def get(self, request, identificador):
        return _respuesta(request, services.obtener(identificador))

    @extend_schema(
        summary='Cambia datos, horario o guía (solo general).',
        request=EditarClinicaSerializer,
        responses={200: ClinicaSerializer},
    )
    def patch(self, request, identificador):
        clinica = services.editar(identificador, _validar(EditarClinicaSerializer, request), request.user)
        return _respuesta(request, clinica)

    @extend_schema(summary='La quita de la lista si fue un registro por error (solo general).', responses={204: None})
    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class EstadoClinicaView(_General):
    """PATCH /api/v1/clinicas/<identificador>/estado   Activa o desactiva la clínica."""

    @extend_schema(
        summary='Activa o desactiva la clínica.',
        request=CambiarEstadoClinicaSerializer,
        responses={200: ClinicaSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoClinicaSerializer, request)
        return _respuesta(request, services.cambiar_estado(identificador, datos["activa"], request.user))


class FotoClinicaView(_General):
    """
    PUT    /api/v1/clinicas/<identificador>/foto   Sube o reemplaza la foto (multipart, campo "foto").
    DELETE /api/v1/clinicas/<identificador>/foto   Quita la foto.
    """

    parser_classes = [MultiPartParser]

    @extend_schema(
        summary='Sube o reemplaza la foto (multipart, campo "foto").',
        request=FotoClinicaSerializer,
        responses={200: ClinicaSerializer},
    )
    def put(self, request, identificador):
        datos = _validar(FotoClinicaSerializer, request)
        return _respuesta(request, services.cambiar_foto(identificador, datos["foto"], request.user))

    @extend_schema(summary='Quita la foto.', responses={200: ClinicaSerializer})
    def delete(self, request, identificador):
        return _respuesta(request, services.quitar_foto(identificador, request.user))


class HistorialClinicaView(_General):
    """GET /api/v1/clinicas/<identificador>/historial   Cambios de la clínica (bitácora), del más nuevo al más antiguo."""

    @extend_schema(
        summary='Cambios de la clínica (bitácora), del más nuevo al más antiguo.',
        responses={200: EventoHistorialSerializer(many=True)},
    )
    def get(self, request, identificador):
        return Response(EventoHistorialSerializer(services.historial(identificador), many=True).data)


class ArchivoClinicaView(APIView):
    """GET /api/v1/archivos/clinicas/<nombre>   Foto de una clínica (pública: la muestran el panel y la app del socio)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(
        summary='Foto de una clínica (pública: la muestran el panel y la app del socio).',
        responses={200: OpenApiTypes.BINARY},
    )
    def get(self, request, nombre):
        ruta = archivos.ruta_foto(nombre, CARPETA_FOTOS)
        if ruta is None:
            raise NotFound()
        respuesta = FileResponse(ruta.open("rb"), content_type="image/webp")
        respuesta["Cache-Control"] = "public, max-age=86400, immutable"
        return respuesta
