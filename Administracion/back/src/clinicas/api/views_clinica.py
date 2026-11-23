"""
Capa HTTP del personal de la clínica (/api/v1/clinica/...): recepción, su clínica y sus recepcionistas.
Cada cuenta solo ve lo de su clínica (clinica_id): la ruta nunca lleva la clínica.
"""
from typing import Any, cast

from drf_spectacular.types import OpenApiTypes
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.api.permisos import EsAdministradorClinica, EsPersonalClinica
from personal.api.serializers import CambiarEstadoSerializer, PersonalSerializer
from personal.aplicacion import services as personal

from clinicas.aplicacion import atenciones, mi_clinica
from clinicas.api.serializers import ClinicaSerializer
from clinicas.api.serializers_clinica import (
    CrearRecepcionistaSerializer,
    EditarMiClinicaSerializer,
    EditarRecepcionistaSerializer,
    FiltroPanelSerializer,
    FiltroPendientesSerializer,
    FiltrosHistorialSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _personal(cuentas, many=False, estado=status.HTTP_200_OK):
    return Response(PersonalSerializer(cuentas, many=many, context=personal.referencias()).data, status=estado)


class _Personal(APIView):
    permission_classes = [IsAuthenticated, EsPersonalClinica]


class _Administrador(APIView):
    permission_classes = [IsAuthenticated, EsAdministradorClinica]


# Recepción
class PendientesView(_Personal):
    """GET /api/v1/clinica/atenciones/pendientes   Socios que pidieron su atención hoy (?dni), por orden de llegada."""

    @extend_schema(summary="Socios que pidieron su atención hoy (?dni), por orden de llegada.",
                   parameters=[FiltroPendientesSerializer], responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        filtro = _validar(FiltroPendientesSerializer, request.query_params)
        return Response({"resultados": atenciones.pendientes(request.user, filtro["dni"])})


class QrAtencionView(_Personal):
    """POST /api/v1/clinica/atenciones/<codigo>/qr   Genera el QR (SVG) que escanea el socio; reemplaza el anterior."""

    @extend_schema(summary="Genera el QR (SVG) que escanea el socio; reemplaza el anterior.", request=None,
                   responses={201: OpenApiTypes.OBJECT})
    def post(self, request, codigo):
        return Response(atenciones.generar_qr(request.user, codigo), status=status.HTTP_201_CREATED)


class AtencionView(_Personal):
    """GET /api/v1/clinica/atenciones/<codigo>   Estado de la atención (la pantalla del QR lo consulta)."""

    @extend_schema(summary="Estado de la atención (la pantalla del QR lo consulta).",
                   responses={200: OpenApiTypes.OBJECT})
    def get(self, request, codigo):
        return Response(atenciones.estado(request.user, codigo))


class AtencionesView(_Personal):
    """GET /api/v1/clinica/atenciones   Atendidas (recepcionista: hoy; administrador: ?desde, hasta), ?dni, pagina."""

    @extend_schema(summary="Atendidas (recepcionista: hoy; administrador: ?desde, hasta), ?dni, pagina.",
                   parameters=[FiltrosHistorialSerializer], responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return Response(atenciones.historial(request.user, _validar(FiltrosHistorialSerializer, request.query_params)))


class ResumenClinicaView(_Personal):
    """GET /api/v1/clinica/resumen   Pendientes ahora, atendidas hoy y en los últimos 7 días."""

    @extend_schema(summary="Pendientes ahora, atendidas hoy y en los últimos 7 días.",
                   responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return Response(atenciones.resumen(request.user))


# Estadísticas y socios atendidos (solo el administrador de la clínica)
class PanelClinicaView(_Administrador):
    """GET /api/v1/clinica/panel   Inicio del administrador: indicadores, atenciones por día, hora y recepcionista."""

    @extend_schema(summary="Inicio del administrador: indicadores, atenciones por día, hora y recepcionista.",
                   parameters=[FiltroPanelSerializer], responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return Response(atenciones.panel(request.user, _validar(FiltroPanelSerializer, request.query_params)["dias"]))


class SociosAtendidosView(_Administrador):
    """GET /api/v1/clinica/socios   Socios atendidos (?desde, hasta, dni, pagina): visitas y última visita."""

    @extend_schema(summary="Socios atendidos (?desde, hasta, dni, pagina): visitas y última visita.",
                   parameters=[FiltrosHistorialSerializer], responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return Response(atenciones.socios_atendidos(
            request.user, _validar(FiltrosHistorialSerializer, request.query_params)))


class VisitasSocioView(_Administrador):
    """GET /api/v1/clinica/socios/<identificador>   Visitas de un socio a esta clínica (?desde, hasta, pagina)."""

    @extend_schema(summary="Visitas de un socio a esta clínica (?desde, hasta, pagina).",
                   parameters=[FiltrosHistorialSerializer], responses={200: OpenApiTypes.OBJECT})
    def get(self, request, identificador):
        return Response(atenciones.visitas(
            request.user, identificador, _validar(FiltrosHistorialSerializer, request.query_params)))


# Su clínica
class MiClinicaView(APIView):
    """
    GET   /api/v1/clinica   Datos, horario y guía de su clínica (todo el personal de la clínica).
    PATCH /api/v1/clinica   Cambia teléfono, correo, horario o guía (solo el administrador de la clínica).
    """

    def get_permissions(self):
        if self.request is not None and self.request.method == "PATCH":
            return [IsAuthenticated(), EsAdministradorClinica()]
        return [IsAuthenticated(), EsPersonalClinica()]

    @extend_schema(summary="Datos, horario y guía de su clínica (todo el personal de la clínica).",
                   responses={200: ClinicaSerializer})
    def get(self, request):
        return Response(ClinicaSerializer(mi_clinica.obtener(request.user), context={"request": request}).data)

    @extend_schema(summary="Cambia teléfono, correo, horario o guía (solo el administrador de la clínica).",
                   request=EditarMiClinicaSerializer, responses={200: ClinicaSerializer})
    def patch(self, request):
        clinica = mi_clinica.editar(request.user, _validar(EditarMiClinicaSerializer, request.data))
        return Response(ClinicaSerializer(clinica, context={"request": request}).data)


# Recepcionistas (solo el administrador de la clínica)
class RecepcionistasView(_Administrador):
    """
    GET  /api/v1/clinica/recepcionistas   Recepcionistas de su clínica.
    POST /api/v1/clinica/recepcionistas   Registra uno y le envía su código de activación.
    """

    @extend_schema(summary="Recepcionistas de su clínica.", responses={200: PersonalSerializer(many=True)})
    def get(self, request):
        return _personal(mi_clinica.recepcionistas(request.user), many=True)

    @extend_schema(summary="Registra uno y le envía su código de activación.", request=CrearRecepcionistaSerializer,
                   responses={201: PersonalSerializer})
    def post(self, request):
        cuenta = mi_clinica.crear_recepcionista(request.user, _validar(CrearRecepcionistaSerializer, request.data))
        return _personal(cuenta, estado=status.HTTP_201_CREATED)


class RecepcionistaView(_Administrador):
    """
    PATCH  /api/v1/clinica/recepcionistas/<identificador>   Cambia nombres, apellidos o DNI.
    DELETE /api/v1/clinica/recepcionistas/<identificador>   Lo quita de la lista (su historial se conserva).
    """

    @extend_schema(summary="Cambia nombres, apellidos o DNI.", request=EditarRecepcionistaSerializer,
                   responses={200: PersonalSerializer})
    def patch(self, request, identificador):
        datos = _validar(EditarRecepcionistaSerializer, request.data)
        return _personal(mi_clinica.editar_recepcionista(request.user, identificador, datos))

    @extend_schema(summary="Lo quita de la lista (su historial se conserva).", responses={204: None})
    def delete(self, request, identificador):
        mi_clinica.eliminar_recepcionista(request.user, identificador)
        return Response(status=status.HTTP_204_NO_CONTENT)


class EstadoRecepcionistaView(_Administrador):
    """PATCH /api/v1/clinica/recepcionistas/<identificador>/estado   Activa o desactiva su cuenta."""

    @extend_schema(summary="Activa o desactiva su cuenta.", request=CambiarEstadoSerializer,
                   responses={200: PersonalSerializer})
    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoSerializer, request.data)
        return _personal(mi_clinica.cambiar_estado_recepcionista(request.user, identificador, datos["activo"]))


class CodigoRecepcionistaView(_Administrador):
    """POST /api/v1/clinica/recepcionistas/<identificador>/codigo-activacion   Reenvía su código de activación."""

    @extend_schema(summary="Reenvía su código de activación.", request=None, responses={202: OpenApiTypes.OBJECT})
    def post(self, request, identificador):
        tiempos = mi_clinica.reenviar_codigo_recepcionista(request.user, identificador)
        return Response(tiempos, status=status.HTTP_202_ACCEPTED)
