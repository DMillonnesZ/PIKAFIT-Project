"""Capa HTTP del módulo reportes: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from django.http import FileResponse
from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.exceptions import NotFound
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.api.permisos import EsAdministradorGimnasio

from reportes.aplicacion import services
from reportes.dominio.constantes import Tipo
from reportes.api.serializers import (
    FiltrosReporteSerializer,
    GenerarReporteSerializer,
    PaginaDescargasSerializer,
    ReporteGeneradoSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


class _Gimnasio(APIView):
    """Todo administrador del gimnasio: la administración general, de todas las sedes; uno de sede, de la suya."""

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]


class OpcionesReportesView(_Gimnasio):
    """GET /api/v1/reportes/opciones   Pestañas que puede ver, rangos de fechas y formatos."""

    @extend_schema(summary='Pestañas que puede ver, rangos de fechas y formatos.',
                   responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return Response(services.opciones(request.user))


class DatosReporteView(_Gimnasio):
    """GET /api/v1/reportes/<tipo>   Datos de la pestaña (?rango, desde, hasta, sede, pagina, por_pagina)."""

    @extend_schema(
        summary='Datos de la pestaña (?rango, desde, hasta, sede, pagina, por_pagina).',
        parameters=[FiltrosReporteSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request, tipo):
        if tipo not in Tipo.values:
            raise NotFound()
        filtros = _validar(FiltrosReporteSerializer, request.query_params)
        return Response(services.consultar(tipo, filtros, request.user))


class DescargasView(_Gimnasio):
    """
    GET  /api/v1/reportes/descargas   Reportes generados, del más nuevo al más antiguo (?pagina, por_pagina).
    POST /api/v1/reportes/descargas   Genera un reporte {tipo, formato, rango, desde, hasta, sede}.
    """

    @extend_schema(
        summary='Reportes generados, del más nuevo al más antiguo (?pagina, por_pagina).',
        parameters=[PaginaDescargasSerializer],
        responses={200: ReporteGeneradoSerializer(many=True)},
    )
    def get(self, request):
        datos = _validar(PaginaDescargasSerializer, request.query_params)
        pagina = services.descargas(request.user, datos["pagina"], datos["por_pagina"])
        pagina["resultados"] = ReporteGeneradoSerializer(pagina["resultados"], many=True).data
        return Response(pagina)

    @extend_schema(
        summary='Genera un reporte {tipo, formato, rango, desde, hasta, sede}.',
        request=GenerarReporteSerializer,
        responses={201: ReporteGeneradoSerializer},
    )
    def post(self, request):
        reporte = services.generar(_validar(GenerarReporteSerializer, request.data), request.user)
        return Response(ReporteGeneradoSerializer(reporte).data, status=status.HTTP_201_CREATED)


class ArchivoReporteView(_Gimnasio):
    """GET /api/v1/reportes/descargas/<identificador>/archivo   El archivo (con sesión: tiene datos personales)."""

    @extend_schema(summary='El archivo (con sesión: tiene datos personales).', responses={200: OpenApiTypes.BINARY})
    def get(self, request, identificador):
        ruta, nombre, tipo = services.archivo(identificador, request.user)
        respuesta = FileResponse(ruta.open("rb"), content_type=tipo, as_attachment=True, filename=nombre)
        respuesta["Cache-Control"] = "no-store"
        return respuesta
