"""
Catálogo de rutinas de todas las sedes: alta con sus ejercicios, edición, destacadas, baja y el GIF o video de cada
ejercicio (subido o generado con IA).

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- Todo el personal del gimnasio explora las rutinas de todas las sedes.
- Un jefe de sede sube rutinas en su sede y solo cambia las de su sede; la gerencia general, todas.
- Solo la gerencia general marca una rutina como destacada (verificada para toda la red).
- Cada ejercicio va ligado a una máquina vigente de la sede de la rutina.
- El video con IA se pide a la cola del servicio externo y se recoge al consultar la rutina (el panel la consulta
  cada pocos segundos mientras se genera).
"""
import logging
import math
import re
import secrets
from dataclasses import dataclass
from datetime import timedelta
from typing import Any

from django.db import connection
from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import (
    ArchivoMuyGrande,
    OperacionNoPermitida,
    RecursoNoEncontrado,
    ServicioNoDisponible,
    SinPermiso,
)
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from maquinas.aplicacion import catalogo as catalogo_maquinas
from maquinas.dominio.constantes import CARPETA_FOTOS as CARPETA_FOTOS_MAQUINAS
from maquinas.persistencia.models import Maquina
from rutinas.aplicacion import generacion
from rutinas.dominio import clasificacion, prompt_video
from rutinas.dominio.constantes import (
    ATAJOS_NIVEL,
    MAXIMO_EJERCICIOS,
    MAXIMO_MEDIO_MB,
    TAMANOS_PAGINA,
    Nivel,
    Objetivo,
)
from rutinas.persistencia import medios
from rutinas.persistencia.models import Ejercicio, Rutina
from sedes.aplicacion import services as sedes
from sedes.persistencia import archivos
from sedes.persistencia.models import Sede

registro = logging.getLogger("rutinas")

CAMPOS_DATOS = ("nombre", "descripcion", "objetivo", "nivel", "duracion_minutos")
MINUTOS_GENERACION = 10  # pasado este tiempo, un video que no llega se da por fallido
ERROR_TARDANZA = "La generación tardó demasiado. Vuelve a intentarlo."
ERROR_GENERACION = "No se pudo generar el video. Prueba con otras indicaciones."
RECOMENDADAS = 3
MAXIMO_CLASIFICACION = 10


# Utilidades internas
def _sede_de_alcance(cuenta):
    """None si la cuenta gestiona todas las sedes; si no, el id de su sede."""
    return None if es_general(cuenta) else cuenta.sede_id


def _vigentes():
    return Rutina.objects.filter(eliminada=False)


def editable(rutina: Rutina, cuenta) -> bool:
    sede_id = _sede_de_alcance(cuenta)
    return sede_id is None or rutina.sede_id == sede_id


def _obtener(identificador) -> Rutina:
    codigo = extraer_codigo(identificador)
    rutina = _vigentes().filter(codigo=codigo).first() if codigo else None
    if rutina is None:
        raise RecursoNoEncontrado("La rutina no existe.")
    return rutina


def _para_cambiar(identificador, cuenta) -> Rutina:
    rutina = _obtener(identificador)
    if not editable(rutina, cuenta):
        raise SinPermiso("Solo puedes cambiar las rutinas de tu sede.")
    return rutina


def _ejercicio(rutina: Rutina, clave: str) -> Ejercicio:
    for ejercicio in rutina.ejercicios:
        if ejercicio.clave == clave:
            return ejercicio
    raise RecursoNoEncontrado("El ejercicio no existe en esta rutina.")


def _resolver_sede(cuenta, identificador_sede) -> Sede:
    """General: la sede que elige (activa). De sede: siempre la suya, y debe estar activa."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None:
        sede = Sede.objects.filter(pk=sede_id, eliminada=False, activa=True).first()
        if sede is None:
            raise OperacionNoPermitida("Tu sede está inactiva: no se pueden subir rutinas en ella.")
        if identificador_sede and extraer_codigo(identificador_sede) != sede.codigo:
            raise SinPermiso("Solo puedes subir rutinas en tu sede.")
        return sede
    if not identificador_sede:
        raise ValidationError({"sede": ["Elige la sede."]})
    return sedes.sede_asignable(identificador_sede)


def _maquinas_vigentes(sede_id):
    return Maquina.objects.filter(eliminada=False, sede_id=sede_id)


def _armar_ejercicios(datos: list[dict], sede_id, anteriores: list[Ejercicio]) -> list[Ejercicio]:
    """Ejercicios nuevos o editados. Un ejercicio que ya existía (misma clave) conserva su GIF o video."""
    maquinas = {m.codigo: m.pk for m in _maquinas_vigentes(sede_id)}
    previos = {ejercicio.clave: ejercicio for ejercicio in anteriores}
    ejercicios, errores = [], {}
    for posicion, dato in enumerate(datos):
        codigo = extraer_codigo(dato["maquina"])
        if codigo not in maquinas:
            errores[f"ejercicios.{posicion}.maquina"] = ["Elige una máquina de la sede de la rutina."]
            continue
        ejercicio = previos.pop(dato.get("clave") or "", None) or Ejercicio(clave=secrets.token_hex(6))
        ejercicio.nombre = dato["nombre"]
        ejercicio.maquina_id = maquinas[codigo]
        ejercicio.series = dato["series"]
        ejercicio.repeticiones = dato["repeticiones"]
        ejercicio.descanso_segundos = dato["descanso_segundos"]
        ejercicios.append(ejercicio)
    if errores:
        raise ValidationError(errores)
    if len(ejercicios) > MAXIMO_EJERCICIOS:
        raise ValidationError({"ejercicios": [f"Agrega hasta {MAXIMO_EJERCICIOS} ejercicios."]})
    return ejercicios


def _con_ejercicio(palabra: str) -> list:
    """_id de las rutinas con algún ejercicio cuyo nombre contiene la palabra (sin importar mayúsculas)."""
    filtro = {"eliminada": False, "ejercicios.nombre": {"$regex": re.escape(palabra), "$options": "i"}}
    return [fila["_id"] for fila in connection.database[Rutina._meta.db_table].find(filtro, {"_id": 1})]


def contexto(rutinas) -> dict[str, Any]:
    """Sedes y máquinas de las rutinas, una consulta cada una (para el serializer)."""
    sedes_ids = {rutina.sede_id for rutina in rutinas}
    maquinas_ids = {e.maquina_id for rutina in rutinas for e in rutina.ejercicios}
    maquinas = list(Maquina.objects.filter(pk__in=list(maquinas_ids))) if maquinas_ids else []
    return {
        "sedes": {sede.pk: sede for sede in Sede.objects.filter(pk__in=list(sedes_ids))} if sedes_ids else {},
        "maquinas": {maquina.pk: maquina for maquina in maquinas},
    }


def _registrar(tipo, cuenta, rutina: Rutina, anterior, nuevo) -> None:
    bitacora.registrar(tipo, cuenta, rutina.codigo, anterior, nuevo)


# Consulta
def consultar(cuenta, filtros: dict[str, Any]) -> dict[str, Any]:
    """Página de rutinas: primero las destacadas y luego las más nuevas."""
    rutinas = _vigentes()
    if filtros.get("mias"):
        rutinas = rutinas.filter(creada_por=cuenta.pk)
    if filtros.get("objetivo"):
        rutinas = rutinas.filter(objetivo__in=filtros["objetivo"])
    if filtros.get("nivel"):
        rutinas = rutinas.filter(nivel__in=filtros["nivel"])
    if filtros.get("sede"):
        rutinas = rutinas.filter(sede_id__in=sedes.ids_de(filtros["sede"]))
    for palabra in filtros.get("busqueda", "").split():
        de_sedes = list(Sede.objects.filter(eliminada=False, nombre__icontains=palabra).values_list("pk", flat=True))
        rutinas = rutinas.filter(
            Q(nombre__icontains=palabra) | Q(descripcion__icontains=palabra)
            | Q(pk__in=_con_ejercicio(palabra)) | Q(sede_id__in=de_sedes)
        )
    por_pagina = filtros.get("por_pagina") or TAMANOS_PAGINA[0]
    total = rutinas.count()
    paginas = max(1, math.ceil(total / por_pagina))
    pagina = min(filtros.get("pagina", 1), paginas)
    inicio = (pagina - 1) * por_pagina
    resultados = list(rutinas.order_by("-destacada", "-fecha_creacion", "-codigo")[inicio: inicio + por_pagina])
    return {"resultados": resultados, "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
            "desde": inicio + 1 if total else 0, "hasta": inicio + len(resultados)}


def resumen(cuenta) -> dict[str, Any]:
    """Cuántas hay, los atajos de la barra de filtros y las opciones del formulario."""
    objetivos = [{"valor": v, "texto": t} for v, t in Objetivo.choices]
    return {
        "total": _vigentes().count(),
        "mias": _vigentes().filter(creada_por=cuenta.pk).count(),
        "puede_destacar": es_general(cuenta),
        "generacion_ia": generacion.disponible(),
        "opciones": {
            "objetivos": objetivos,
            "niveles": [{"valor": v, "texto": t} for v, t in Nivel.choices],
            "atajos": [{"clave": "objetivo", **o} for o in objetivos]
            + [{"clave": "nivel", "valor": v, "texto": t} for v, t in ATAJOS_NIVEL],
            "maximo_ejercicios": MAXIMO_EJERCICIOS,
            "maximo_medio_mb": MAXIMO_MEDIO_MB,
        },
    }


def maquinas_para(cuenta, identificador_sede) -> list[dict[str, Any]]:
    """Máquinas vigentes de la sede donde va la rutina (para ligar cada ejercicio)."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is None:
        codigo = extraer_codigo(identificador_sede)
        sede = Sede.objects.filter(codigo=codigo, eliminada=False).first() if codigo else None
        if sede is None:
            raise RecursoNoEncontrado("La sede no existe.")
        sede_id = sede.pk
    maquinas = list(_maquinas_vigentes(sede_id).order_by("nombre", "codigo_equipo"))
    categorias = catalogo_maquinas.mapa([m.categoria_id for m in maquinas])
    resultado = []
    for maquina in maquinas:
        categoria = categorias.get(maquina.categoria_id)
        detalle = " · ".join(filter(None, [categoria.nombre if categoria else "", maquina.get_estado_display()]))
        resultado.append({"valor": maquina.identificador, "texto": f"{maquina.nombre} ({maquina.codigo_equipo})",
                          "descripcion": detalle, "disponible": maquina.disponible, "con_foto": bool(maquina.foto)})
    return resultado


def obtener(identificador) -> Rutina:
    """La rutina con sus videos con IA al día (recoge los que ya terminaron)."""
    rutina = _obtener(identificador)
    if rutina.portada_generacion_id or any(ejercicio.generacion_id for ejercicio in rutina.ejercicios):
        _recoger_videos(rutina)
        rutina = _obtener(identificador)
    return rutina


# Alta, edición, destacada y baja
def crear(datos: dict[str, Any], cuenta) -> Rutina:
    sede = _resolver_sede(cuenta, datos.get("sede"))
    rutina = Rutina(**{campo: datos[campo] for campo in CAMPOS_DATOS}, sede_id=sede.pk, creada_por=cuenta.pk)
    rutina.ejercicios = _armar_ejercicios(datos["ejercicios"], sede.pk, [])
    rutina.full_clean()
    rutina.save()
    try:
        _registrar(TipoEvento.ALTA_RUTINA, cuenta, rutina, "",
                   f"{rutina.nombre} · {len(rutina.ejercicios)} ejercicios · {sede.nombre}")
    except Exception:
        Rutina.objects.filter(pk=rutina.pk).delete()  # sin transacciones: no queda una rutina sin registro
        raise
    registro.info("Alta de la rutina %s en la sede %s (por %s)", rutina.codigo, sede.codigo, cuenta.codigo)
    return rutina


def editar(identificador, datos: dict[str, Any], cuenta) -> Rutina:
    """Reemplaza los datos y la lista de ejercicios; los que se quitan pierden su GIF o video."""
    rutina = _para_cambiar(identificador, cuenta)
    sede_id = rutina.sede_id
    if datos.get("sede"):
        actual = Sede.objects.filter(pk=rutina.sede_id).first()
        if actual is None or extraer_codigo(datos["sede"]) != actual.codigo:
            if _sede_de_alcance(cuenta) is not None:
                raise SinPermiso("Solo la gerencia general cambia la sede de una rutina.")
            sede_id = sedes.sede_asignable(datos["sede"]).pk
    anteriores = list(rutina.ejercicios)
    ejercicios = _armar_ejercicios(datos["ejercicios"], sede_id, anteriores)
    for campo in CAMPOS_DATOS:
        setattr(rutina, campo, datos[campo])
    rutina.sede_id = sede_id
    rutina.ejercicios = ejercicios
    rutina.fecha_actualizacion = timezone.now()
    rutina.full_clean()
    rutina.save()
    claves = {ejercicio.clave for ejercicio in ejercicios}
    for ejercicio in anteriores:
        if ejercicio.clave not in claves:
            medios.borrar(ejercicio.medio)
    _registrar(TipoEvento.CAMBIO_RUTINA, cuenta, rutina, "", f"{rutina.nombre} · {len(ejercicios)} ejercicios")
    return rutina


def destacar(identificador, destacada: bool, cuenta) -> Rutina:
    if not es_general(cuenta):
        raise SinPermiso("Solo la gerencia general destaca rutinas.")
    rutina = _obtener(identificador)
    if rutina.destacada == destacada:
        return rutina
    rutina.destacada = destacada
    rutina.save(update_fields=["destacada"])
    _registrar(TipoEvento.DESTACADO_RUTINA, cuenta, rutina, rutina.nombre, "destacada" if destacada else "sin destacar")
    return rutina


def eliminar(identificador, cuenta) -> None:
    """Sale del catálogo y de las recomendaciones; su historial queda en la bitácora."""
    rutina = _para_cambiar(identificador, cuenta)
    rutina.eliminada = True
    rutina.fecha_actualizacion = timezone.now()
    rutina.save(update_fields=["eliminada", "fecha_actualizacion"])
    try:
        _registrar(TipoEvento.ELIMINACION_RUTINA, cuenta, rutina, rutina.nombre, "eliminada")
    except Exception:
        Rutina.objects.filter(pk=rutina.pk).update(eliminada=False)
        raise
    medios.borrar(rutina.portada)
    for ejercicio in rutina.ejercicios:
        medios.borrar(ejercicio.medio)


# GIF o video de la rutina (portada) y de cada ejercicio. "clave" es la del ejercicio; None, la portada.
PORTADA = {"medio": "portada", "medio_tipo": "portada_tipo", "generacion_id": "portada_generacion_id",
           "generacion_desde": "portada_generacion_desde", "generacion_error": "portada_generacion_error"}


@dataclass(frozen=True)
class _Medio:
    """Lo que interesa del GIF o video de un destino (la portada o un ejercicio)."""

    clave: str | None
    medio: str
    generacion_id: str
    generacion_desde: Any


def _medio_de(rutina: Rutina, clave: str | None) -> _Medio:
    if clave is None:
        return _Medio(None, rutina.portada, rutina.portada_generacion_id, rutina.portada_generacion_desde)
    ejercicio = _ejercicio(rutina, clave)
    return _Medio(clave, ejercicio.medio, ejercicio.generacion_id, ejercicio.generacion_desde)


def _actualizar(rutina: Rutina, clave: str | None, valores: dict[str, Any], solo_si_pedido: str | None = None) -> bool:
    """
    Cambia los campos del medio de la portada o de un ejercicio. Con solo_si_pedido, solo si ese video con IA sigue
    pedido: si dos consultas lo recogen a la vez, una sola lo guarda.
    """
    if clave is None:
        filtro: dict[str, Any] = {"_id": rutina.pk}
        if solo_si_pedido is not None:
            filtro["portada_generacion_id"] = solo_si_pedido
        campos = {PORTADA[campo]: valor for campo, valor in valores.items()}
    else:
        condicion = {"clave": clave, **({"generacion_id": solo_si_pedido} if solo_si_pedido is not None else {})}
        filtro = {"_id": rutina.pk, "ejercicios": {"$elemMatch": condicion}}
        campos = {f"ejercicios.$.{campo}": valor for campo, valor in valores.items()}
    resultado = connection.database[Rutina._meta.db_table].update_one(
        filtro, {"$set": {**campos, "fecha_actualizacion": timezone.now()}})
    return resultado.matched_count == 1


def _poner_medio(rutina: Rutina, clave: str | None, nombre: str, tipo: str, solo_si_pedido: str | None = None) -> bool:
    return _actualizar(rutina, clave, {"medio": nombre, "medio_tipo": tipo, "generacion_id": "",
                                       "generacion_desde": None, "generacion_error": ""}, solo_si_pedido)


def _a_bitacora(clave: str | None) -> str:
    return "portada" if clave is None else clave


def cambiar_medio(identificador, clave: str | None, archivo, cuenta) -> Rutina:
    rutina = _para_cambiar(identificador, cuenta)
    anterior = _medio_de(rutina, clave).medio
    nombre, tipo = medios.guardar(archivo.read())
    if not _poner_medio(rutina, clave, nombre, tipo):
        medios.borrar(nombre)
        raise RecursoNoEncontrado("El ejercicio no existe en esta rutina.")
    medios.borrar(anterior)
    _registrar(TipoEvento.CAMBIO_MEDIO_RUTINA, cuenta, rutina, _a_bitacora(clave),
               {"gif": "GIF subido", "foto": "foto subida"}.get(tipo, "video subido"))
    return _obtener(identificador)


def quitar_medio(identificador, clave: str | None, cuenta) -> Rutina:
    rutina = _para_cambiar(identificador, cuenta)
    anterior = _medio_de(rutina, clave).medio
    if anterior and _poner_medio(rutina, clave, "", ""):
        medios.borrar(anterior)
        _registrar(TipoEvento.CAMBIO_MEDIO_RUTINA, cuenta, rutina, _a_bitacora(clave), "quitado")
    return _obtener(identificador)


def generar_medio(identificador, clave: str | None, indicaciones: str, persona: str | None, usar_foto: bool,
                  cuenta) -> Rutina:
    """
    Pide el video de un ejercicio (o de la portada de la rutina) a la IA con el contexto que ya está en la base:
    máquina, categoría, músculos e impacto; para la portada, el primer ejercicio y el nombre y objetivo de la rutina.
    Sin persona elegida se alternan mujer y hombre por ejercicio. Si la máquina tiene foto y se pide, el video parte de
    ella. El panel lo recoge consultando la rutina.
    """
    rutina = _para_cambiar(identificador, cuenta)
    if _medio_de(rutina, clave).generacion_id:
        raise OperacionNoPermitida("Este video ya se está generando.")
    ejercicio = rutina.ejercicios[0] if clave is None else _ejercicio(rutina, clave)
    posicion = [e.clave for e in rutina.ejercicios].index(ejercicio.clave)
    maquina = Maquina.objects.filter(pk=ejercicio.maquina_id).first()
    opciones = catalogo_maquinas.mapa([maquina.categoria_id, *maquina.grupos_ids]) if maquina else {}
    categoria = opciones.get(maquina.categoria_id) if maquina else None
    foto = archivos.ruta_foto(maquina.foto, CARPETA_FOTOS_MAQUINAS) if usar_foto and maquina and maquina.foto else None
    contexto = prompt_video.Contexto(
        ejercicio=ejercicio.nombre,
        maquina=maquina.nombre if maquina else "",
        categoria=categoria.nombre if categoria else "",
        grupos=[opciones[pk].nombre for pk in (maquina.grupos_ids if maquina else []) if pk in opciones],
        impacto=maquina.impacto if maquina else "",
        persona=persona or ("mujer" if posicion % 2 == 0 else "hombre"),
        indicaciones=indicaciones,
        con_foto=foto is not None,
        rutina=f"{rutina.nombre} ({rutina.get_objetivo_display()})" if clave is None else "",
    )
    imagen = (foto.read_bytes(), "image/webp") if foto else None
    pedido = generacion.iniciar(*prompt_video.armar(contexto), imagen=imagen)
    _actualizar(rutina, clave, {"generacion_id": pedido, "generacion_desde": timezone.now(), "generacion_error": ""})
    _registrar(TipoEvento.CAMBIO_MEDIO_RUTINA, cuenta, rutina, _a_bitacora(clave), "video pedido a la IA")
    registro.info("Video con IA pedido para la rutina %s (%s, por %s)", rutina.codigo, _a_bitacora(clave),
                  cuenta.codigo)
    return _obtener(identificador)


def _recoger_videos(rutina: Rutina) -> None:
    """Guarda los videos con IA que ya terminaron (de la portada y de los ejercicios) o anota por qué fallaron."""
    limite = timezone.now() - timedelta(minutes=MINUTOS_GENERACION)
    destinos = [_medio_de(rutina, None), *(_medio_de(rutina, e.clave) for e in rutina.ejercicios)]
    for destino in destinos:
        if not destino.generacion_id:
            continue
        vencido = destino.generacion_desde is None or destino.generacion_desde < limite

        def fallo(mensaje, destino=destino):
            _actualizar(rutina, destino.clave, {"generacion_id": "", "generacion_desde": None,
                                                 "generacion_error": mensaje}, destino.generacion_id)

        try:
            contenido = generacion.resultado(destino.generacion_id)
        except (generacion.Pendiente, ServicioNoDisponible, OperacionNoPermitida):
            if vencido:
                fallo(ERROR_TARDANZA)
            continue  # se vuelve a intentar en la próxima consulta
        except generacion.Fallida:
            fallo(ERROR_GENERACION)
            continue
        try:
            nombre, tipo = medios.guardar(contenido)
        except (ValidationError, ArchivoMuyGrande):
            fallo(ERROR_GENERACION)
            continue
        if _poner_medio(rutina, destino.clave, nombre, tipo, solo_si_pedido=destino.generacion_id):
            medios.borrar(destino.medio)
        else:
            medios.borrar(nombre)  # otra consulta ya lo guardó


# Clasificación (panel "Clasificación con IA")
def _impacto_maximo(rutina: Rutina, maquinas: dict) -> str | None:
    orden = clasificacion.ORDEN_IMPACTO
    impactos = [maquinas[e.maquina_id].impacto for e in rutina.ejercicios if e.maquina_id in maquinas]
    return max(impactos, key=lambda impacto: orden.get(impacto, 0)) if impactos else None


def clasificar(perfil: clasificacion.Perfil, cantidad: int = RECOMENDADAS) -> dict[str, Any]:
    """Indicadores del perfil y las rutinas que mejor le quedan, con su porcentaje de coincidencia."""
    rutinas = [rutina for rutina in _vigentes() if rutina.ejercicios]
    datos = contexto(rutinas)
    puntuadas = sorted(
        ((clasificacion.puntaje(perfil, r.objetivo, r.nivel, _impacto_maximo(r, datos["maquinas"])), r)
         for r in rutinas),
        key=lambda par: (-par[0], -int(par[1].destacada), -par[1].fecha_creacion.timestamp()),
    )
    elegidas = puntuadas[: min(cantidad, MAXIMO_CLASIFICACION)]
    return {
        "perfil": {
            "objetivo": perfil.objetivo, "imc": perfil.imc, "masa_muscular": perfil.masa_muscular,
            "movilidad_limitada": perfil.movilidad_limitada, "molestias": perfil.molestias,
            "nivel_sugerido": Nivel(clasificacion.nivel_sugerido(perfil)).label,
            "indicadores": clasificacion.indicadores(perfil),
        },
        "recomendadas": [{"rutina": rutina, "coincidencia": puntos} for puntos, rutina in elegidas],
        "contexto": datos,
    }
