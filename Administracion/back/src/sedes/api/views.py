"""Capa HTTP del módulo sedes: recibe, valida con el serializer, delega en services y responde."""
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

from cuenta.api.permisos import EsAdministradorGeneral, EsAdministradorGimnasio

from sedes.persistencia import archivos
from sedes.aplicacion import services
from sedes.dominio import ubigeo
from sedes.api.serializers import (
    CambiarEstadoSedeSerializer,
    CrearSedeSerializer,
    EditarSedeSerializer,
    FotoSedeSerializer,
    SedeSerializer,
)


def _validar(serializer_class, request) -> dict[str, Any]:
    serializer = serializer_class(data=request.data)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _respuesta(request, sedes, many=False, estado=status.HTTP_200_OK):
    """Serializa una o varias sedes con sus administradores asignados."""
    lista = sedes if many else [sedes]
    contexto = {"request": request, "administradores": services.administradores_por_sede(lista)}
    return Response(SedeSerializer(sedes, many=many, context=contexto).data, status=estado)


class _General(APIView):
    """Escritura: solo la administración general (sede principal)."""

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]


class SedesView(APIView):
    """
    GET  /api/v1/sedes   General: todas (la principal primero). De sede: solo la suya.
    POST /api/v1/sedes   Registra una sede (solo general). La primera queda como principal.
    """

    def get_permissions(self):
        if self.request.method == "GET":
            return [IsAuthenticated(), EsAdministradorGimnasio()]
        return [IsAuthenticated(), EsAdministradorGeneral()]

    @extend_schema(
        summary='General: todas (la principal primero). De sede: solo la suya.',
        responses={200: SedeSerializer},
    )
    def get(self, request):
        return _respuesta(request, services.listar(request.user), many=True)

    @extend_schema(
        summary='Registra una sede (solo general). La primera queda como principal.',
        request=CrearSedeSerializer,
        responses={201: SedeSerializer},
    )
    def post(self, request):
        sede = services.crear(_validar(CrearSedeSerializer, request), request.user)
        return _respuesta(request, sede, estado=status.HTTP_201_CREATED)


class SedeView(APIView):
    """
    GET    /api/v1/sedes/<identificador>   Detalle (general o su propia sede).
    PATCH  /api/v1/sedes/<identificador>   Cambia sus datos (solo general).
    DELETE /api/v1/sedes/<identificador>   La quita de la lista si fue un registro por error (solo general).
    """

    def get_permissions(self):
        if self.request.method == "GET":
            return [IsAuthenticated(), EsAdministradorGimnasio()]
        return [IsAuthenticated(), EsAdministradorGeneral()]

    @extend_schema(summary='Detalle (general o su propia sede).', responses={200: SedeSerializer})
    def get(self, request, identificador):
        return _respuesta(request, services.obtener(identificador, request.user))

    @extend_schema(
        summary='Cambia sus datos (solo general).',
        request=EditarSedeSerializer,
        responses={200: SedeSerializer},
    )
    def patch(self, request, identificador):
        sede = services.editar(identificador, _validar(EditarSedeSerializer, request), request.user)
        return _respuesta(request, sede)

    @extend_schema(summary='La quita de la lista si fue un registro por error (solo general).', responses={204: None})
    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class EstadoSedeView(_General):
    """PATCH /api/v1/sedes/<identificador>/estado   Activa o desactiva la sede."""

    @extend_schema(
        summary='Activa o desactiva la sede.',
        request=CambiarEstadoSedeSerializer,
        responses={200: SedeSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoSedeSerializer, request)
        return _respuesta(request, services.cambiar_estado(identificador, datos["activa"], request.user))


class PrincipalSedeView(_General):
    """POST /api/v1/sedes/<identificador>/principal   La marca como sede principal (quita la marca a la anterior)."""

    @extend_schema(
        summary='La marca como sede principal (quita la marca a la anterior).',
        request=None,
        responses={200: SedeSerializer},
    )
    def post(self, request, identificador):
        return _respuesta(request, services.establecer_principal(identificador, request.user))


class FotoSedeView(_General):
    """
    PUT    /api/v1/sedes/<identificador>/foto   Sube o reemplaza la foto (multipart, campo "foto").
    DELETE /api/v1/sedes/<identificador>/foto   Quita la foto.
    """

    parser_classes = [MultiPartParser]

    @extend_schema(
        summary='Sube o reemplaza la foto (multipart, campo "foto").',
        request=FotoSedeSerializer,
        responses={200: SedeSerializer},
    )
    def put(self, request, identificador):
        datos = _validar(FotoSedeSerializer, request)
        return _respuesta(request, services.cambiar_foto(identificador, datos["foto"], request.user))

    @extend_schema(summary='Quita la foto.', responses={200: SedeSerializer})
    def delete(self, request, identificador):
        return _respuesta(request, services.quitar_foto(identificador, request.user))


class ArchivoSedeView(APIView):
    """
    GET /api/v1/archivos/sedes/<nombre>   Foto de una sede (pública: la muestran el panel y la app del socio).
    El nombre es aleatorio y solo se aceptan los que genera el back.
    """

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(
        summary='Foto de una sede (pública: la muestran el panel y la app del socio).',
        responses={200: OpenApiTypes.BINARY},
    )
    def get(self, request, nombre):
        ruta = archivos.ruta_foto(nombre)
        if ruta is None:
            raise NotFound()
        respuesta = FileResponse(ruta.open("rb"), content_type="image/webp")
        respuesta["Cache-Control"] = "public, max-age=86400, immutable"  # el nombre cambia si cambia la foto
        return respuesta


class UbigeoView(APIView):
    """
    GET /api/v1/ubigeo   Departamentos, provincias y distritos del Perú para las listas de la dirección.
    Es fijo: el navegador lo guarda un día.
    """

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]

    @extend_schema(
        summary='Departamentos, provincias y distritos del Perú para las listas de la dirección.',
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        respuesta = Response(ubigeo.catalogo())
        respuesta["Cache-Control"] = "private, max-age=86400"
        return respuesta
