"""Capa HTTP del catálogo de rutinas: recibe, valida con el serializer, delega en services y responde."""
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

from cuenta.api.permisos import EsPersonalGimnasio
from rutinas.api.serializers import (
    DestacadaSerializer,
    FiltrosRutinasSerializer,
    GenerarSerializer,
    MaquinasSedeSerializer,
    MedioSerializer,
    PerfilSerializer,
    RutinaEntradaSerializer,
    RutinaSerializer,
    validar_rutina,
)
from rutinas.aplicacion import services
from rutinas.dominio.clasificacion import PERFIL_EJEMPLO, Perfil
from rutinas.persistencia import medios


def _validar(serializer_class, datos) -> dict[str, Any]:
    serializer = serializer_class(data=datos)
    serializer.is_valid(raise_exception=True)
    return dict(cast(dict[str, Any], serializer.validated_data))


def _contexto(request, rutinas, datos=None) -> dict[str, Any]:
    return {"request": request, "cuenta": request.user, **(datos or services.contexto(rutinas))}


def _respuesta(request, rutina, estado=status.HTTP_200_OK):
    return Response(RutinaSerializer(rutina, context=_contexto(request, [rutina])).data, status=estado)


def _clasificacion(request, perfil: Perfil, cantidad: int = services.RECOMENDADAS):
    resultado = services.clasificar(perfil, cantidad)
    contexto = _contexto(request, [], resultado.pop("contexto"))
    recomendadas = [
        {"rutina": RutinaSerializer(item["rutina"], context=contexto).data, "coincidencia": item["coincidencia"]}
        for item in resultado["recomendadas"]
    ]
    return Response({**resultado, "recomendadas": recomendadas})


class _Gimnasio(APIView):
    """Todo el personal del gimnasio explora el catálogo; cada servicio decide qué puede cambiar."""

    permission_classes = [IsAuthenticated, EsPersonalGimnasio]


class RutinasView(_Gimnasio):
    """
    GET  /api/v1/rutinas   Página de rutinas (?pagina, por_pagina, busqueda, objetivo, nivel, sede, mias).
    POST /api/v1/rutinas   Sube una rutina con sus ejercicios.
    """

    @extend_schema(summary="Página de rutinas.", parameters=[FiltrosRutinasSerializer],
                   responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        pagina = services.consultar(request.user, _validar(FiltrosRutinasSerializer, request.query_params))
        rutinas = pagina.pop("resultados")
        datos = RutinaSerializer(rutinas, many=True, context=_contexto(request, rutinas)).data
        return Response({**pagina, "resultados": datos})

    @extend_schema(summary="Sube una rutina con sus ejercicios.", request=RutinaEntradaSerializer,
                   responses={201: RutinaSerializer})
    def post(self, request):
        rutina = services.crear(validar_rutina(request.data), request.user)
        return _respuesta(request, rutina, status.HTTP_201_CREATED)


class ResumenRutinasView(_Gimnasio):
    """GET /api/v1/rutinas/resumen   Totales, atajos de filtros y opciones del formulario."""

    @extend_schema(summary="Totales, atajos de filtros y opciones del formulario.",
                   responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return Response(services.resumen(request.user))


class MaquinasRutinaView(_Gimnasio):
    """GET /api/v1/rutinas/maquinas?sede   Máquinas de la sede para ligar cada ejercicio."""

    @extend_schema(summary="Máquinas de la sede para ligar cada ejercicio.", parameters=[MaquinasSedeSerializer],
                   responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        sede = _validar(MaquinasSedeSerializer, request.query_params)["sede"]
        return Response(services.maquinas_para(request.user, sede))


class ClasificacionView(_Gimnasio):
    """
    GET  /api/v1/rutinas/clasificacion   Clasificación para el perfil de ejemplo.
    POST /api/v1/rutinas/clasificacion   Clasificación para otro perfil de ejemplo {objetivo, imc, masa_muscular, …}.
    """

    @extend_schema(summary="Clasificación para el perfil de ejemplo.", responses={200: OpenApiTypes.OBJECT})
    def get(self, request):
        return _clasificacion(request, PERFIL_EJEMPLO)

    @extend_schema(summary="Clasificación para otro perfil de ejemplo.", request=PerfilSerializer,
                   responses={200: OpenApiTypes.OBJECT})
    def post(self, request):
        datos = _validar(PerfilSerializer, request.data)
        cantidad = datos.pop("cantidad")
        return _clasificacion(request, Perfil(**datos), cantidad)


class RutinaView(_Gimnasio):
    """
    GET    /api/v1/rutinas/<identificador>   Detalle (recoge los videos con IA que ya terminaron).
    PUT    /api/v1/rutinas/<identificador>   Reemplaza sus datos y ejercicios.
    DELETE /api/v1/rutinas/<identificador>   La quita del catálogo.
    """

    @extend_schema(summary="Detalle.", responses={200: RutinaSerializer})
    def get(self, request, identificador):
        return _respuesta(request, services.obtener(identificador))

    @extend_schema(summary="Reemplaza sus datos y ejercicios.", request=RutinaEntradaSerializer,
                   responses={200: RutinaSerializer})
    def put(self, request, identificador):
        datos = validar_rutina(request.data)
        return _respuesta(request, services.editar(identificador, datos, request.user))

    @extend_schema(summary="La quita del catálogo.", responses={204: None})
    def delete(self, request, identificador):
        services.eliminar(identificador, request.user)
        return Response(status=status.HTTP_204_NO_CONTENT)


class DestacadaRutinaView(_Gimnasio):
    """PATCH /api/v1/rutinas/<identificador>/destacada   La marca o desmarca (solo la gerencia general)."""

    @extend_schema(summary="La marca o desmarca como destacada.", request=DestacadaSerializer,
                   responses={200: RutinaSerializer})
    def patch(self, request, identificador):
        datos = _validar(DestacadaSerializer, request.data)
        return _respuesta(request, services.destacar(identificador, datos["destacada"], request.user))


class MedioEjercicioView(_Gimnasio):
    """PUT / DELETE /api/v1/rutinas/<identificador>/ejercicios/<clave>/medio   Sube o quita la foto, el GIF o el video."""

    parser_classes = [MultiPartParser]

    @extend_schema(summary='Sube o reemplaza la foto, el GIF o el video (multipart "medio").', request=MedioSerializer,
                   responses={200: RutinaSerializer})
    def put(self, request, identificador, clave):
        datos = _validar(MedioSerializer, request.data)
        return _respuesta(request, services.cambiar_medio(identificador, clave, datos["medio"], request.user))

    @extend_schema(summary="Quita la foto, el GIF o el video.", responses={200: RutinaSerializer})
    def delete(self, request, identificador, clave):
        return _respuesta(request, services.quitar_medio(identificador, clave, request.user))


class PortadaRutinaView(MedioEjercicioView):
    """PUT / DELETE /api/v1/rutinas/<identificador>/portada   Sube o quita la foto, el GIF o el video propio de la rutina."""

    @extend_schema(summary='Sube o reemplaza la portada (multipart "medio").', request=MedioSerializer,
                   responses={200: RutinaSerializer})
    def put(self, request, identificador, clave=None):
        return super().put(request, identificador, None)

    @extend_schema(summary="Quita la portada (vuelve a usarse la del primer ejercicio).",
                   responses={200: RutinaSerializer})
    def delete(self, request, identificador, clave=None):
        return super().delete(request, identificador, None)


class GenerarMedioView(_Gimnasio):
    """POST /api/v1/rutinas/<identificador>/ejercicios/<clave>/medio/ia   Pide el video del ejercicio a la IA."""

    @extend_schema(summary="Pide el video del ejercicio a la IA.", request=GenerarSerializer,
                   responses={202: RutinaSerializer})
    def post(self, request, identificador, clave):
        datos = _validar(GenerarSerializer, request.data)
        indicaciones = " ".join(datos["indicaciones"].split())
        rutina = services.generar_medio(identificador, clave, indicaciones, datos["persona"], datos["usar_foto"],
                                        request.user)
        return _respuesta(request, rutina, status.HTTP_202_ACCEPTED)


class GenerarPortadaView(GenerarMedioView):
    """POST /api/v1/rutinas/<identificador>/portada/ia   Pide a la IA el video de portada de la rutina."""

    @extend_schema(summary="Pide a la IA el video de portada de la rutina.", request=GenerarSerializer,
                   responses={202: RutinaSerializer})
    def post(self, request, identificador, clave=None):
        return super().post(request, identificador, None)


class ArchivoRutinaView(APIView):
    """GET /api/v1/archivos/rutinas/<nombre>   Foto, GIF o video (público: lo muestran el panel y la app)."""

    authentication_classes = []
    permission_classes = [AllowAny]

    @extend_schema(summary="Foto, GIF o video de la portada o de un ejercicio.", responses={200: OpenApiTypes.BINARY})
    def get(self, request, nombre):
        encontrado = medios.ruta(nombre)
        if encontrado is None:
            raise NotFound()
        ruta, tipo = encontrado
        respuesta = FileResponse(ruta.open("rb"), content_type=tipo)
        respuesta["Cache-Control"] = "public, max-age=86400, immutable"
        return respuesta
