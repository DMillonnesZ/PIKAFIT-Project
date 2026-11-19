"""Capa HTTP del módulo comunicados: recibe, valida con el serializer, delega en services y responde."""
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

from cuenta.api.permisos import EsAdministradorGimnasio
from sedes.persistencia import archivos

from comunicados.aplicacion import services
from comunicados.dominio.constantes import CARPETA_FOTOS
from comunicados.api.serializers import (
    ComunicadoSerializer,
    CrearComunicadoSerializer,
    EditarComunicadoSerializer,
    EventoSerializer,
    FiltrosComunicadosSerializer,
    FotoComunicadoSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _respuesta(request, comunicado, estado=status.HTTP_200_OK):
    contexto = {"request": request, **services.contexto([comunicado], request.user)}
    return Response(ComunicadoSerializer(comunicado, context=contexto).data, status=estado)


class _Gimnasio(APIView):
    """Todo administrador del gimnasio: la administración general, en todas las sedes; uno de sede, en la suya."""

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]


class ComunicadosView(_Gimnasio):
    """
    GET  /api/v1/comunicados   Página de comunicados (?pagina, por_pagina, busqueda, estado, periodo, sede).
    POST /api/v1/comunicados   Crea uno: lo publica, lo programa o lo guarda como borrador (campo "accion").
    """

    @extend_schema(
        summary='Página de comunicados (?pagina, por_pagina, busqueda, estado, periodo, sede).',
        parameters=[FiltrosComunicadosSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        pagina = services.consultar(request.user, _validar(FiltrosComunicadosSerializer, request.query_params))
        comunicados = pagina.pop("resultados")
        contexto = {"request": request, **services.contexto(comunicados, request.user)}
        return Response({**pagina, "resultados": ComunicadoSerializer(comunicados, many=True, context=contexto).data})

    @extend_schema(
        summary='Crea uno: lo publica, lo programa o lo guarda como borrador (campo "accion").',
        request=CrearComunicadoSerializer,
        responses={201: ComunicadoSerializer},
    )
    def post(self, request):
        comunicado = services.crear(_validar(CrearComunicadoSerializer, request.data), request.user)
        return _respuesta(request, comunicado, status.HTTP_201_CREATED)


class ResumenComunicadosView(_Gimnasio):
    """GET /api/v1/comunicados/resumen   Tarjetas (?sede), última actividad y las opciones de filtros."""

    @extend_schema(
        summary='Tarjetas (?sede), última actividad y las opciones de filtros.',
        responses={200: EventoSerializer(many=True)},
    )
    def get(self, request):
        datos = services.resumen(request.user, request.query_params.get("sede"))
        datos["actividad"] = EventoSerializer(datos["actividad"], many=True).data
        return Response(datos)


class ComunicadoView(_Gimnasio):
    """
    GET    /api/v1/comunicados/<identificador>   Detalle.
    PATCH  /api/v1/comunicados/<identificador>   Cambia lo enviado (publicado: solo contenido y "visible hasta").
    DELETE /api/v1/comunicados/<identificador>   Elimina un borrador o un programado.
    """

    @extend_schema(summary='Detalle.', responses={200: ComunicadoSerializer})
    def get(self, request, identificador):
        return _respuesta(request, services.obtener(identificador, request.user))

    @extend_schema(
        summary='Cambia lo enviado (publicado: solo contenido y "visible hasta").',
        request=EditarComunicadoSerializer,
        responses={200: ComunicadoSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(EditarComunicadoSerializer, request.data)
        return _respuesta(request, services.editar(identificador, datos, request.user))

    @extend_schema(summary='Elimina un borrador o un programado.', responses={204: None})
    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class PublicarComunicadoView(_Gimnasio):
    """POST /api/v1/comunicados/<identificador>/publicar   Publica ya un borrador o un programado."""

    @extend_schema(
        summary='Publica ya un borrador o un programado.',
        request=None,
        responses={200: ComunicadoSerializer},
    )
    def post(self, request, identificador):
        return _respuesta(request, services.publicar(identificador, request.user))


class ArchivarComunicadoView(_Gimnasio):
    """POST /api/v1/comunicados/<identificador>/archivar   Lo retira de la app (queda su historial)."""

    @extend_schema(
        summary='Lo retira de la app (queda su historial).',
        request=None,
        responses={200: ComunicadoSerializer},
    )
    def post(self, request, identificador):
        return _respuesta(request, services.archivar(identificador, request.user))


class DuplicarComunicadoView(_Gimnasio):
    """POST /api/v1/comunicados/<identificador>/duplicar   Copia como borrador nuevo."""

    @extend_schema(summary='Copia como borrador nuevo.', request=None, responses={201: ComunicadoSerializer})
    def post(self, request, identificador):
        return _respuesta(request, services.duplicar(identificador, request.user), status.HTTP_201_CREATED)


class FotoComunicadoView(_Gimnasio):
    """PUT / DELETE /api/v1/comunicados/<identificador>/foto   Sube, reemplaza o quita la imagen (multipart "foto")."""

    parser_classes = [MultiPartParser]

    @extend_schema(
        summary='Sube, reemplaza o quita la imagen (multipart "foto").',
        request=FotoComunicadoSerializer,
        responses={200: ComunicadoSerializer},
    )
    def put(self, request, identificador):
        datos = _validar(FotoComunicadoSerializer, request.data)
        return _respuesta(request, services.cambiar_foto(identificador, datos["foto"], request.user))

    @extend_schema(
        summary='Sube, reemplaza o quita la imagen (multipart "foto").',
        responses={200: ComunicadoSerializer},
    )
    def delete(self, request, identificador):
        return _respuesta(request, services.quitar_foto(identificador, request.user))


class HistorialComunicadoView(_Gimnasio):
    """GET /api/v1/comunicados/<identificador>/historial   Cambios del comunicado (bitácora)."""

    @extend_schema(summary='Cambios del comunicado (bitácora).', responses={200: EventoSerializer(many=True)})
    def get(self, request, identificador):
        return Response(EventoSerializer(services.historial(identificador, request.user), many=True).data)


class ArchivoComunicadoView(APIView):
    """GET /api/v1/archivos/comunicados/<nombre>   Imagen de un comunicado (pública: la muestran el panel y la app)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(
        summary='Imagen de un comunicado (pública: la muestran el panel y la app).',
        responses={200: OpenApiTypes.BINARY},
    )
    def get(self, request, nombre):
        ruta = archivos.ruta_foto(nombre, CARPETA_FOTOS)
        if ruta is None:
            raise NotFound()
        respuesta = FileResponse(ruta.open("rb"), content_type="image/webp")
        respuesta["Cache-Control"] = "public, max-age=86400, immutable"
        return respuesta
