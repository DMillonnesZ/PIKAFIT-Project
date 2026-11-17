"""Capa HTTP del módulo máquinas: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from django.http import FileResponse, HttpResponse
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

from maquinas.aplicacion import catalogo, services
from maquinas.dominio.constantes import CARPETA_FOTOS
from maquinas.api.serializers import (
    CambiarEstadoSerializer,
    CrearMaquinaSerializer,
    CrearOpcionSerializer,
    EditarOpcionSerializer,
    EditarMaquinaSerializer,
    EventoHistorialSerializer,
    FiltrosMaquinasSerializer,
    FotoMaquinaSerializer,
    MaquinaSerializer,
    OpcionSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _respuesta(request, maquina, estado=status.HTTP_200_OK):
    contexto = {"request": request, **services.contexto([maquina])}
    return Response(MaquinaSerializer(maquina, context=contexto).data, status=estado)


class _Gimnasio(APIView):
    """Todo administrador del gimnasio: la administración general, todas las sedes; uno de sede, solo la suya."""

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]


class MaquinasView(_Gimnasio):
    """
    GET  /api/v1/maquinas   Página de máquinas (?pagina, por_pagina, busqueda, sede, estado, categoria, grupo).
    POST /api/v1/maquinas   Registra una máquina y genera su QR.
    """

    @extend_schema(
        summary='Página de máquinas (?pagina, por_pagina, busqueda, sede, estado, categoria, grupo).',
        parameters=[FiltrosMaquinasSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        pagina = services.consultar(request.user, _validar(FiltrosMaquinasSerializer, request.query_params))
        maquinas = pagina.pop("resultados")
        contexto = {"request": request, **services.contexto(maquinas)}
        return Response({**pagina, "resultados": MaquinaSerializer(maquinas, many=True, context=contexto).data})

    @extend_schema(
        summary='Registra una máquina y genera su QR.',
        request=CrearMaquinaSerializer,
        responses={201: MaquinaSerializer},
    )
    def post(self, request):
        maquina = services.crear(_validar(CrearMaquinaSerializer, request.data), request.user)
        return _respuesta(request, maquina, status.HTTP_201_CREATED)


class ResumenMaquinasView(_Gimnasio):
    """GET /api/v1/maquinas/resumen   Tarjetas por estado (?sede) y los catálogos de categorías, grupos y estados."""

    @extend_schema(
        summary='Tarjetas por estado (?sede) y los catálogos de categorías, grupos y estados.',
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        return Response(services.resumen(request.user, request.query_params.get("sede")))


class MaquinaView(_Gimnasio):
    """
    GET    /api/v1/maquinas/<identificador>   Detalle.
    PATCH  /api/v1/maquinas/<identificador>   Cambia sus datos (la sede, solo la administración general).
    DELETE /api/v1/maquinas/<identificador>   La quita de la lista (el historial se conserva).
    """

    @extend_schema(summary='Detalle.', responses={200: MaquinaSerializer})
    def get(self, request, identificador):
        return _respuesta(request, services.obtener(identificador, request.user))

    @extend_schema(
        summary='Cambia sus datos (la sede, solo la administración general).',
        request=EditarMaquinaSerializer,
        responses={200: MaquinaSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(EditarMaquinaSerializer, request.data)
        return _respuesta(request, services.editar(identificador, datos, request.user))

    @extend_schema(summary='La quita de la lista (el historial se conserva).', responses={204: None})
    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class EstadoMaquinaView(_Gimnasio):
    """PATCH /api/v1/maquinas/<identificador>/estado   Operativa, en mantenimiento o fuera de servicio."""

    @extend_schema(
        summary='Operativa, en mantenimiento o fuera de servicio.',
        request=CambiarEstadoSerializer,
        responses={200: MaquinaSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoSerializer, request.data)
        return _respuesta(request, services.cambiar_estado(identificador, datos["estado"], request.user))


class FotoMaquinaView(_Gimnasio):
    """PUT / DELETE /api/v1/maquinas/<identificador>/foto   Sube, reemplaza o quita la foto (multipart "foto")."""

    parser_classes = [MultiPartParser]

    @extend_schema(
        summary='Sube, reemplaza o quita la foto (multipart "foto").',
        request=FotoMaquinaSerializer,
        responses={200: MaquinaSerializer},
    )
    def put(self, request, identificador):
        datos = _validar(FotoMaquinaSerializer, request.data)
        return _respuesta(request, services.cambiar_foto(identificador, datos["foto"], request.user))

    @extend_schema(summary='Sube, reemplaza o quita la foto (multipart "foto").', responses={200: MaquinaSerializer})
    def delete(self, request, identificador):
        return _respuesta(request, services.quitar_foto(identificador, request.user))


class QrMaquinaView(_Gimnasio):
    """GET /api/v1/maquinas/<identificador>/qr   QR de la máquina en PNG para imprimir (CA-015.3)."""

    @extend_schema(summary='QR de la máquina en PNG para imprimir (CA-015.3).', responses={200: OpenApiTypes.BINARY})
    def get(self, request, identificador):
        contenido, nombre = services.qr_png(identificador, request.user)
        respuesta = HttpResponse(contenido, content_type="image/png")
        respuesta["Content-Disposition"] = f'attachment; filename="{nombre}"'
        respuesta["Cache-Control"] = "no-store"
        return respuesta


class HistorialMaquinaView(_Gimnasio):
    """GET /api/v1/maquinas/<identificador>/historial   Cambios de la máquina (bitácora)."""

    @extend_schema(summary='Cambios de la máquina (bitácora).', responses={200: EventoHistorialSerializer(many=True)})
    def get(self, request, identificador):
        return Response(EventoHistorialSerializer(services.historial(identificador, request.user), many=True).data)


class ArchivoMaquinaView(APIView):
    """GET /api/v1/archivos/maquinas/<nombre>   Foto de una máquina (pública: la muestran el panel y la app)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(
        summary='Foto de una máquina (pública: la muestran el panel y la app).',
        responses={200: OpenApiTypes.BINARY},
    )
    def get(self, request, nombre):
        ruta = archivos.ruta_foto(nombre, CARPETA_FOTOS)
        if ruta is None:
            raise NotFound()
        respuesta = FileResponse(ruta.open("rb"), content_type="image/webp")
        respuesta["Cache-Control"] = "public, max-age=86400, immutable"
        return respuesta


def _opcion(opcion, estado=status.HTTP_200_OK):
    datos = {"identificador": opcion.identificador, "nombre": opcion.nombre, "descripcion": opcion.descripcion,
             "activa": opcion.activa, "en_uso": catalogo.en_uso(opcion)}
    return Response(OpcionSerializer(datos).data, status=estado)


class CatalogoMaquinasView(APIView):
    """
    GET  /api/v1/maquinas/catalogo   Categorías y grupos musculares con cuántas máquinas usan cada uno.
    POST /api/v1/maquinas/catalogo   Agrega una opción {tipo, nombre, descripcion} (solo la administración general).
    """

    def get_permissions(self):
        clases = [IsAuthenticated, EsAdministradorGimnasio if self.request.method == "GET" else EsAdministradorGeneral]
        return [clase() for clase in clases]

    @extend_schema(
        summary='Categorías y grupos musculares con cuántas máquinas usan cada uno.',
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        return Response(catalogo.listar())

    @extend_schema(
        summary='Agrega una opción {tipo, nombre, descripcion} (solo la administración general).',
        request=CrearOpcionSerializer,
        responses={201: OpcionSerializer},
    )
    def post(self, request):
        opcion = catalogo.crear(_validar(CrearOpcionSerializer, request.data), request.user)
        return _opcion(opcion, status.HTTP_201_CREATED)


class OpcionMaquinaView(APIView):
    """
    PATCH  /api/v1/maquinas/catalogo/<identificador>   Renombra, cambia la descripción o activa/desactiva.
    DELETE /api/v1/maquinas/catalogo/<identificador>   Elimina una opción que ninguna máquina usa.
    """

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]

    @extend_schema(
        summary='Renombra, cambia la descripción o activa/desactiva.',
        request=EditarOpcionSerializer,
        responses={200: OpcionSerializer},
    )
    def patch(self, request, identificador):
        return _opcion(catalogo.editar(identificador, _validar(EditarOpcionSerializer, request.data), request.user))

    @extend_schema(summary='Elimina una opción que ninguna máquina usa.', responses={204: None})
    def delete(self, request, identificador):
        catalogo.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)
