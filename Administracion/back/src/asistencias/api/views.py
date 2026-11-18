"""Capa HTTP de las asistencias: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.api.permisos import EsAdministradorGimnasio
from sedes.persistencia.models import Sede
from socios.aplicacion import services as socios
from socios.dominio import estados, fechas

from asistencias.aplicacion import services
from asistencias.api.serializers import (
    AsistenciaSerializer,
    FiltrosAsistenciasSerializer,
    FiltrosMovimientosSerializer,
    MovimientoSerializer,
    RegistrarAsistenciaSerializer,
    RegistroAsistenciaSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _pagina(pagina: dict) -> dict:
    filas = pagina.pop("resultados")
    return {**pagina, "resultados": AsistenciaSerializer(filas, many=True, context=services.contexto(filas)).data}


class _Gimnasio(APIView):
    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]


class AsistenciasView(_Gimnasio):
    """
    GET  /api/v1/asistencias   Asistencias de un día (?fecha, hoy por defecto; ?sede, pagina, por_pagina).
    POST /api/v1/asistencias   Registra el ingreso o la salida con el pase QR que leyó el escáner (o el DNI).
    """

    @extend_schema(
        summary="Asistencias de un día (?fecha, hoy por defecto; ?sede, pagina, por_pagina).",
        parameters=[FiltrosAsistenciasSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        filtros = _validar(FiltrosAsistenciasSerializer, request.query_params)
        pagina = services.del_dia(request.user, filtros)
        return Response({**_pagina(pagina), "fecha": pagina["fecha"].isoformat()})

    @extend_schema(
        summary="Registra el ingreso o la salida con el pase QR que leyó el escáner (o el DNI).",
        request=RegistrarAsistenciaSerializer,
        responses={201: RegistroAsistenciaSerializer, 200: RegistroAsistenciaSerializer},
    )
    def post(self, request):
        datos = _validar(RegistrarAsistenciaSerializer, request.data)
        if datos.get("qr"):
            resultado = services.registrar(datos["qr"], datos.get("sede"), request.user)
        else:
            resultado = services.registrar_manual(datos["dni"], datos.get("sede"), request.user)
        socio = resultado["socio"]
        contexto = {
            "estado_detalle": estados.detalle(socio, fechas.hoy(), socios.dias_aviso()),
            "sede_socio": Sede.objects.filter(pk=socio.sede_id).first(),
        }
        codigo = status.HTTP_201_CREATED if resultado["estado"] == "registrada" else status.HTTP_200_OK
        return Response(RegistroAsistenciaSerializer(resultado, context=contexto).data, status=codigo)


class MovimientosView(_Gimnasio):
    """GET /api/v1/asistencias/movimientos   Ingresos y salidas del rango (?rango, desde, hasta, sede, tipo, busqueda)."""

    @extend_schema(
        summary="Ingresos y salidas del rango (?rango, desde, hasta, sede, tipo, busqueda, pagina, por_pagina).",
        parameters=[FiltrosMovimientosSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request):
        filtros = _validar(FiltrosMovimientosSerializer, request.query_params)
        pagina = services.movimientos(request.user, filtros)
        filas, rango = pagina.pop("resultados"), pagina.pop("rango")
        contexto = services.contexto([fila["asistencia"] for fila in filas])
        return Response({
            **pagina,
            "rango": {"desde": rango.desde.isoformat(), "hasta": rango.hasta.isoformat(), "texto": rango.texto},
            "resultados": MovimientoSerializer(filas, many=True, context=contexto).data,
        })


class AsistenciasSocioView(_Gimnasio):
    """GET /api/v1/socios/<identificador>/asistencias   Historial de asistencias del socio (?pagina, por_pagina)."""

    @extend_schema(
        summary="Historial de asistencias del socio (?pagina, por_pagina).",
        parameters=[FiltrosAsistenciasSerializer],
        responses={200: OpenApiTypes.OBJECT},
    )
    def get(self, request, identificador):
        filtros = _validar(FiltrosAsistenciasSerializer, request.query_params)
        pagina = services.de_socio(identificador, request.user, filtros)
        pagina.pop("socio")
        return Response(_pagina(pagina))
