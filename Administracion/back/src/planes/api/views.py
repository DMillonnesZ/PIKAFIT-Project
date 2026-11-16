"""Capa HTTP del catálogo de planes: recibe, valida con el serializer, delega en services y responde."""
from typing import Any, cast

from django.http import FileResponse
from rest_framework import status
from rest_framework.exceptions import NotFound
from rest_framework.parsers import MultiPartParser
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView

from cuenta.aplicacion.alcance import es_general
from cuenta.api.permisos import EsAdministradorGeneral, EsAdministradorGimnasio
from sedes.persistencia import archivos

from planes.aplicacion import estadisticas, services
from planes.api.serializers import (
    CambiarEstadoPlanSerializer,
    CrearPlanSerializer,
    DetallePlanSerializer,
    EditarPlanSerializer,
    EventoHistorialSerializer,
    FiltrosPlanesSerializer,
    FotoPlanSerializer,
    PaginaSerializer,
    PlanSerializer,
    SuscripcionSerializer,
)


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _sede(request):
    """None: la administración general ve los números de todas las sedes; uno de sede, solo los de la suya."""
    return None if es_general(request.user) else request.user.sede_id


def _contexto(request, planes) -> dict[str, Any]:
    return {"request": request, "socios": services.socios_por_plan(planes, _sede(request))}


def _detalle(request, plan, estado=status.HTTP_200_OK):
    """El plan con sus números y sus últimas suscripciones: lo devuelven el detalle y cada cambio."""
    contexto = _contexto(request, [plan])
    contexto["estadisticas"] = estadisticas.del_plan(plan, _sede(request))
    contexto["ultimas"] = estadisticas.ultimas(plan, _sede(request))
    return Response(DetallePlanSerializer(plan, context=contexto).data, status=estado)


class _LecturaGimnasioEscrituraGeneral(APIView):
    """Todo administrador del gimnasio consulta (para el alta de socios); solo la administración general modifica."""

    def get_permissions(self):
        if self.request.method == "GET":
            return [IsAuthenticated(), EsAdministradorGimnasio()]
        return [IsAuthenticated(), EsAdministradorGeneral()]


class PlanesView(_LecturaGimnasioEscrituraGeneral):
    """
    GET  /api/v1/planes   Catálogo (activos primero), con filtros ?busqueda, ?estado y ?tipo.
    POST /api/v1/planes   Crea un plan (solo general).
    """

    def get(self, request):
        planes = services.listar(_validar(FiltrosPlanesSerializer, request.query_params))
        return Response(PlanSerializer(planes, many=True, context=_contexto(request, planes)).data)

    def post(self, request):
        plan = services.crear(_validar(CrearPlanSerializer, request.data), request.user)
        return _detalle(request, plan, status.HTTP_201_CREATED)


class ResumenPlanesView(APIView):
    """GET /api/v1/planes/resumen   Tarjetas de la pantalla y los tipos de plan que hay (para el filtro)."""

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]

    def get(self, request):
        return Response(estadisticas.resumen(_sede(request)))


class PlanView(_LecturaGimnasioEscrituraGeneral):
    """
    GET    /api/v1/planes/<identificador>   Detalle con sus números y sus últimas suscripciones.
    PATCH  /api/v1/planes/<identificador>   Cambia sus datos (solo general).
    DELETE /api/v1/planes/<identificador>   Lo quita de la lista si no tiene membresías (solo general).
    """

    def get(self, request, identificador):
        return _detalle(request, services.obtener(identificador))

    def patch(self, request, identificador):
        plan = services.editar(identificador, _validar(EditarPlanSerializer, request.data), request.user)
        return _detalle(request, plan)

    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class EstadoPlanView(APIView):
    """PATCH /api/v1/planes/<identificador>/estado   Activa o desactiva el plan (solo general)."""

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]

    def patch(self, request, identificador):
        datos = _validar(CambiarEstadoPlanSerializer, request.data)
        return _detalle(request, services.cambiar_estado(identificador, datos["activo"], request.user))


class FotoPlanView(APIView):
    """
    PUT    /api/v1/planes/<identificador>/foto   Sube o reemplaza la foto (multipart, campo "foto"; solo general).
    DELETE /api/v1/planes/<identificador>/foto   Quita la foto (solo general).
    """

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]
    parser_classes = [MultiPartParser]

    def put(self, request, identificador):
        datos = _validar(FotoPlanSerializer, request.data)
        return _detalle(request, services.cambiar_foto(identificador, datos["foto"], request.user))

    def delete(self, request, identificador):
        return _detalle(request, services.quitar_foto(identificador, request.user))


class SuscripcionesPlanView(APIView):
    """GET /api/v1/planes/<identificador>/suscripciones?pagina=   Membresías del plan, de la más reciente."""

    permission_classes = [IsAuthenticated, EsAdministradorGimnasio]

    def get(self, request, identificador):
        pagina = _validar(PaginaSerializer, request.query_params)["pagina"]
        datos = estadisticas.suscripciones(services.obtener(identificador), _sede(request), pagina)
        datos["resultados"] = SuscripcionSerializer(datos["resultados"], many=True).data
        return Response(datos)


class HistorialPlanView(APIView):
    """GET /api/v1/planes/<identificador>/historial   Cambios del plan (bitácora), solo la administración general."""

    permission_classes = [IsAuthenticated, EsAdministradorGeneral]

    def get(self, request, identificador):
        return Response(EventoHistorialSerializer(services.historial(identificador), many=True).data)


class ArchivoPlanView(APIView):
    """GET /api/v1/archivos/planes/<nombre>   Foto de un plan (pública: la muestran el panel y la app del socio)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    def get(self, request, nombre):
        ruta = archivos.ruta_foto(nombre, services.CARPETA_FOTOS)
        if ruta is None:
            raise NotFound()
        respuesta = FileResponse(ruta.open("rb"), content_type="image/webp")
        respuesta["Cache-Control"] = "public, max-age=86400, immutable"
        return respuesta
