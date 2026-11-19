"""Capa HTTP del módulo socios: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.api.permisos import EsAdministradorGimnasio

from socios.aplicacion import estadisticas, services
from socios.api.serializers import (
    CambiarEstadoSocioSerializer,
    CrearSocioSerializer,
    DetalleSocioSerializer,
    EditarSocioSerializer,
    FiltrosSociosSerializer,
    RenovarMembresiaSerializer,
    SocioSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _detalle(socio, estado=status.HTTP_200_OK):
    """El socio con su historial de membresías: lo devuelven el detalle y cada cambio."""
    contexto = services.contexto([socio])
    contexto["membresias"] = services.membresias_de(socio)
    contexto["renovacion_inicio"] = services.inicio_renovacion(socio, contexto["hoy"])
    return Response(DetalleSocioSerializer(socio, context=contexto).data, status=estado)


class _Gimnasio(APIView):
    """Todo administrador del gimnasio: la administración general ve todas las sedes; uno de sede, solo la suya."""

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]


class SociosView(_Gimnasio):
    """
    GET  /api/v1/socios   Página de socios con filtros (?pagina, busqueda, estado, plan, sede, alta_desde, alta_hasta).
    POST /api/v1/socios   Alta del socio con su membresía (409 SOCIO_RENOVABLE si ya existe con la membresía vencida).
    """

    @extend_schema(
        summary='Página de socios con filtros (?pagina, busqueda, estado, plan, sede, alta_desde, alta_hasta).',
        parameters=[FiltrosSociosSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        filtros = _validar(FiltrosSociosSerializer, request.query_params)
        pagina = services.consultar(request.user, filtros)
        socios = pagina.pop("resultados")
        datos = SocioSerializer(socios, many=True, context=services.contexto(socios)).data
        return Response({**pagina, "resultados": datos})

    @extend_schema(
        summary='Alta del socio con su membresía (409 SOCIO_RENOVABLE si ya existe con la membresía vencida).',
        request=CrearSocioSerializer,
        responses={201: DetalleSocioSerializer},
    )
    def post(self, request):
        socio = services.crear(_validar(CrearSocioSerializer, request.data), request.user)
        return _detalle(socio, status.HTTP_201_CREATED)


class ResumenSociosView(_Gimnasio):
    """GET /api/v1/socios/resumen   Tarjetas: socios totales, nuevos del mes, activos e ingresos del mes (?sede)."""

    @extend_schema(
        summary='Tarjetas: socios totales, nuevos del mes, activos e ingresos del mes (?sede).',
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        sede_id = services.sede_de_consulta(request.user, request.query_params.get("sede"))
        return Response(estadisticas.tarjetas(sede_id))


class SocioView(_Gimnasio):
    """
    GET   /api/v1/socios/<identificador>   Detalle con el historial de membresías.
    PATCH /api/v1/socios/<identificador>   Cambia sus datos (la sede, solo la administración general).
    """

    @extend_schema(summary='Detalle con el historial de membresías.', responses={200: DetalleSocioSerializer})
    def get(self, request, identificador):
        return _detalle(services.obtener(identificador, request.user))

    @extend_schema(
        summary='Cambia sus datos (la sede, solo la administración general).',
        request=EditarSocioSerializer,
        responses={200: DetalleSocioSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(EditarSocioSerializer, request.data)
        return _detalle(services.editar(identificador, datos, request.user))


class EstadoSocioView(_Gimnasio):
    """PATCH /api/v1/socios/<identificador>/estado   Activa o desactiva la cuenta del socio."""

    @extend_schema(
        summary='Activa o desactiva la cuenta del socio.',
        request=CambiarEstadoSocioSerializer,
        responses={200: DetalleSocioSerializer},
    )
    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoSocioSerializer, request.data)
        return _detalle(services.cambiar_estado(identificador, datos["activo"], request.user))


class MembresiasSocioView(_Gimnasio):
    """POST /api/v1/socios/<identificador>/membresias   Renueva la membresía (registra una nueva)."""

    @extend_schema(
        summary='Renueva la membresía (registra una nueva).',
        request=RenovarMembresiaSerializer,
        responses={201: DetalleSocioSerializer},
    )
    def post(self, request, identificador):
        datos = _validar(RenovarMembresiaSerializer, request.data)
        return _detalle(services.renovar(identificador, datos, request.user), status.HTTP_201_CREATED)



class CodigoActivacionSocioView(_Gimnasio):
    """
    POST /api/v1/socios/<identificador>/codigo-activacion   Envía un código nuevo para activar la app (por ejemplo,
    porque el anterior venció y el socio se acercó a su sede).
    """

    @extend_schema(
        summary='Envía un código nuevo para activar la app (si el anterior venció).',
        request=None,
        responses={202: DetalleSocioSerializer},
    )
    def post(self, request, identificador):
        return _detalle(services.reenviar_codigo(identificador, request.user), status.HTTP_202_ACCEPTED)
