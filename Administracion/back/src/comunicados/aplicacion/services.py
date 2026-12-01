"""
Comunicados del gimnasio para los socios: borradores, programados, publicados, finalizados y archivados.
No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.

- El estado no se guarda: se calcula con "borrador", "archivado" y las fechas de publicación y de fin.
- Alcance por sede: la gerencia general publica en todas las sedes o en una; un jefe de sede, solo
  en la suya (y ve, sin poder cambiarlos, los de la gerencia general para todas las sedes).
- Publicado ya no vuelve a borrador ni cambia de sede o fecha; se retira archivándolo. Solo se elimina lo que aún
  no se publicó.
- Sin transacciones en MongoDB: si un paso falla se deshace lo anterior a mano.
"""
import logging
import math
import operator
import secrets
import shutil
from datetime import timedelta
from functools import reduce
from typing import Any

from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from core.excepciones import OperacionNoPermitida, RecursoNoEncontrado, SinPermiso
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from cuenta.persistencia.models import Administrador
from sedes.persistencia import archivos
from sedes.aplicacion import services as sedes
from sedes.persistencia.models import Sede

from comunicados.dominio import textos
from comunicados.dominio.constantes import (
    CARPETA_FOTOS,
    DIAS_DEL_MES,
    DIAS_MAXIMOS_PROGRAMACION,
    LARGO_TITULO,
    PERIODOS,
    TAMANOS_PAGINA,
    Accion,
    Estado,
    Tipo,
)
from comunicados.persistencia.models import Comunicado

registro = logging.getLogger("comunicados")

CAMPOS_CONTENIDO = ("titulo", "mensaje", "tipo", "visible_hasta")
NOMBRES_CAMPOS = {"titulo": "título", "mensaje": "mensaje", "tipo": "tipo", "visible_hasta": "visible hasta",
                  "sede_id": "sede", "notificar": "notificación", "fecha_publicacion": "fecha de publicación",
                  "foto": "imagen"}
SIN_PUBLICAR = (Estado.BORRADOR, Estado.PROGRAMADO)
MENSAJE_SIN_SEDES = "Aún no hay sedes activas. Primero registra una sede en Sedes."
LIMITE_ACTIVIDAD = 5
LIMITE_RECIENTES = 5
LARGO_RESUMEN = 120


# Estado (calculado)
def estado_de(comunicado: Comunicado, ahora=None) -> str:
    ahora = ahora or timezone.now()
    if comunicado.archivado:
        return Estado.ARCHIVADO
    if comunicado.borrador or comunicado.fecha_publicacion is None:
        return Estado.BORRADOR
    if comunicado.fecha_publicacion > ahora:
        return Estado.PROGRAMADO
    if comunicado.visible_hasta is not None and comunicado.visible_hasta <= ahora:
        return Estado.FINALIZADO
    return Estado.PUBLICADO


def _q_estado(estado: str, ahora) -> Q:
    """El mismo cálculo de estado_de, como filtro de la base de datos."""
    vigente = Q(archivado=False, borrador=False)
    return {
        Estado.ARCHIVADO: Q(archivado=True),
        Estado.BORRADOR: Q(archivado=False, borrador=True),
        Estado.PROGRAMADO: vigente & Q(fecha_publicacion__gt=ahora),
        Estado.FINALIZADO: vigente & Q(fecha_publicacion__lte=ahora, visible_hasta__lte=ahora),
        Estado.PUBLICADO: vigente & Q(fecha_publicacion__lte=ahora)
        & (Q(visible_hasta__isnull=True) | Q(visible_hasta__gt=ahora)),
    }[Estado(estado)]


# Alcance
def _sede_de_alcance(cuenta):
    """None si la cuenta ve todas las sedes; si no, el id de su sede."""
    return None if es_general(cuenta) else cuenta.sede_id


def _de_alcance(cuenta):
    """General: todos. De sede: los de su sede y los de la gerencia general para todas las sedes."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is None:
        return Comunicado.objects.all()
    return Comunicado.objects.filter(Q(sede_id=sede_id) | Q(sede_id__isnull=True))


def editable(comunicado: Comunicado, cuenta) -> bool:
    sede_id = _sede_de_alcance(cuenta)
    return sede_id is None or comunicado.sede_id == sede_id


def _obtener(identificador, cuenta, para_cambiar=True) -> Comunicado:
    codigo = extraer_codigo(identificador)
    comunicado = _de_alcance(cuenta).filter(codigo=codigo).first() if codigo else None
    if comunicado is None:
        raise RecursoNoEncontrado("El comunicado no existe.")
    if para_cambiar and not editable(comunicado, cuenta):
        raise SinPermiso("Este comunicado es de la gerencia general: solo puedes verlo.")
    return comunicado


def _resolver_sede(cuenta, identificador_sede):
    """General: la sede elegida (activa) o None para todas. De sede: siempre la suya, y debe estar activa."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None:
        sede = Sede.objects.filter(pk=sede_id, eliminada=False, activa=True).first()
        if sede is None:
            raise OperacionNoPermitida("Tu sede está inactiva: no se pueden publicar comunicados en ella.")
        if identificador_sede and extraer_codigo(identificador_sede) != sede.codigo:
            raise SinPermiso("Solo puedes publicar comunicados en tu sede.")
        return sede.pk
    if not identificador_sede:
        return None
    return sedes.sede_asignable(identificador_sede).pk


def _aplicar_publicacion(comunicado: Comunicado, accion: str, fecha_programada, ahora) -> None:
    if accion == Accion.BORRADOR:
        comunicado.borrador, comunicado.fecha_publicacion = True, None
    elif accion == Accion.PUBLICAR:
        comunicado.borrador, comunicado.fecha_publicacion = False, ahora
    else:
        if fecha_programada is None:
            raise ValidationError({"fecha_programada": ["Elige la fecha y hora de publicación."]})
        if fecha_programada <= ahora:
            raise ValidationError({"fecha_programada": ["Elige una fecha y hora que aún no pasó."]})
        if fecha_programada > ahora + timedelta(days=DIAS_MAXIMOS_PROGRAMACION):
            raise ValidationError({"fecha_programada": ["Se puede programar como máximo a un año."]})
        comunicado.borrador, comunicado.fecha_publicacion = False, fecha_programada


def _validar_vigencia(comunicado: Comunicado, ahora) -> None:
    if comunicado.visible_hasta is None:
        return
    inicio = comunicado.fecha_publicacion or ahora
    if comunicado.visible_hasta <= max(inicio, ahora):
        raise ValidationError({"visible_hasta": ["Debe ser posterior a la publicación."]})


def _registrar(tipo, cuenta, comunicado: Comunicado, que: str) -> None:
    bitacora.registrar(tipo, cuenta, comunicado.codigo, comunicado.titulo, que)


# Consulta
def sede_de_consulta(cuenta, identificador_sede):
    """De sede: no filtra (ya está acotado). General: la sede elegida o, sin elegir, None (todas)."""
    if _sede_de_alcance(cuenta) is not None or not identificador_sede:
        return None
    codigo = extraer_codigo(identificador_sede)
    sede = Sede.objects.filter(codigo=codigo, eliminada=False).first() if codigo else None
    if sede is None:
        raise RecursoNoEncontrado("La sede no existe.")
    return sede.pk


def _filtrar_sede(comunicados, sede_id):
    """Los de esa sede más los de todas las sedes (también le llegan a sus socios)."""
    return comunicados if sede_id is None else comunicados.filter(Q(sede_id=sede_id) | Q(sede_id__isnull=True))


def _filtrar_sedes(cuenta, comunicados, identificadores):
    """Los de las sedes elegidas más los de todas las sedes. De sede: no filtra (ya está acotado)."""
    if _sede_de_alcance(cuenta) is not None or not identificadores:
        return comunicados
    return comunicados.filter(Q(sede_id__in=sedes.ids_de(identificadores)) | Q(sede_id__isnull=True))


def consultar(cuenta, filtros: dict[str, Any]) -> dict[str, Any]:
    """Página de comunicados con filtros (en cada uno vale cualquiera de los elegidos), los más nuevos primero."""
    ahora = timezone.now()
    comunicados = _filtrar_sedes(cuenta, _de_alcance(cuenta), filtros.get("sede", []))
    if filtros.get("busqueda"):
        texto = filtros["busqueda"]
        comunicados = comunicados.filter(Q(titulo__icontains=texto) | Q(mensaje__icontains=texto))
    if filtros.get("estado"):
        condiciones = (_q_estado(estado, ahora) for estado in filtros["estado"])
        comunicados = comunicados.filter(reduce(operator.or_, condiciones))
    if filtros.get("periodo"):
        comunicados = comunicados.filter(fecha_creacion__gte=ahora - timedelta(days=int(filtros["periodo"])))

    por_pagina = filtros.get("por_pagina") or TAMANOS_PAGINA[0]
    total = comunicados.count()
    paginas = max(1, math.ceil(total / por_pagina))
    pagina = min(filtros.get("pagina", 1), paginas)
    inicio = (pagina - 1) * por_pagina
    resultados = list(comunicados.order_by("-fecha_creacion")[inicio:inicio + por_pagina])
    return {
        "resultados": resultados, "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
        "desde": inicio + 1 if total else 0, "hasta": inicio + len(resultados),
    }


def contexto(comunicados, cuenta) -> dict[str, Any]:
    """Sedes y autores en una consulta cada uno, y la cuenta (para saber si puede cambiarlo)."""
    sedes_ids = {c.sede_id for c in comunicados if c.sede_id}
    autores_ids = {c.autor_id for c in comunicados}
    return {
        "sedes": {s.pk: s for s in Sede.objects.filter(pk__in=list(sedes_ids))} if sedes_ids else {},
        "autores": {a.pk: a for a in Administrador.objects.filter(pk__in=list(autores_ids))} if autores_ids else {},
        "cuenta": cuenta,
        "ahora": timezone.now(),
    }


def _actividad(codigos, limite) -> list[dict[str, Any]]:
    registros = RegistroBitacora.objects.filter(tipo__in=list(textos.TIPOS))
    if codigos is not None:
        registros = registros.filter(afectado__in=list(codigos))
    return [{"fecha": r.fecha, "responsable": r.realizado_por_nombre, "accion": textos.actividad(r)}
            for r in registros.order_by("-fecha")[:limite]]


def resumen(cuenta, identificador_sede=None) -> dict[str, Any]:
    """Tarjetas (total, del último mes, publicados, borradores y programados), última actividad y opciones."""
    ahora = timezone.now()
    comunicados = _filtrar_sede(_de_alcance(cuenta), sede_de_consulta(cuenta, identificador_sede))
    filtrado = _sede_de_alcance(cuenta) is not None or bool(identificador_sede)
    return {
        "total": comunicados.count(),  # sin ninguno: la pantalla muestra "Aún no hay comunicados"
        "total_mes": comunicados.filter(fecha_creacion__gte=ahora - timedelta(days=DIAS_DEL_MES)).count(),
        "publicados": comunicados.filter(_q_estado(Estado.PUBLICADO, ahora)).count(),
        "borradores": comunicados.filter(_q_estado(Estado.BORRADOR, ahora)).count(),
        "programados": comunicados.filter(_q_estado(Estado.PROGRAMADO, ahora)).count(),
        "actividad": _actividad(comunicados.values_list("codigo", flat=True) if filtrado else None, LIMITE_ACTIVIDAD),
        "opciones": {
            "tipos": [{"valor": v, "texto": t} for v, t in Tipo.choices],
            "estados": [{"valor": v, "texto": t} for v, t in Estado.choices],
            "periodos": [{"valor": v, "texto": t} for v, t in PERIODOS],
        },
    }


def obtener(identificador, cuenta) -> Comunicado:
    return _obtener(identificador, cuenta, para_cambiar=False)


# Alta
def crear(datos: dict[str, Any], cuenta) -> Comunicado:
    ahora = timezone.now()
    comunicado = Comunicado(
        **{campo: datos[campo] for campo in CAMPOS_CONTENIDO if campo in datos},
        notificar=datos.get("notificar", False),
        sede_id=_resolver_sede(cuenta, datos.get("sede")),
        autor_id=cuenta.pk,
    )
    _aplicar_publicacion(comunicado, datos["accion"], datos.get("fecha_programada"), ahora)
    _validar_vigencia(comunicado, ahora)
    comunicado.full_clean()
    comunicado.save()
    try:
        _registrar(TipoEvento.ALTA_COMUNICADO, cuenta, comunicado, estado_de(comunicado, ahora))
    except Exception:
        Comunicado.objects.filter(pk=comunicado.pk).delete()
        raise
    registro.info("Nuevo comunicado %s (%s) por %s", comunicado.codigo, estado_de(comunicado), cuenta.codigo)
    return comunicado


# Edición
def editar(identificador, datos: dict[str, Any], cuenta) -> Comunicado:
    """
    Contenido y "visible hasta" siempre (salvo archivado). Sede, notificación y publicación solo antes de publicar.
    """
    ahora = timezone.now()
    comunicado = _obtener(identificador, cuenta)
    estado = estado_de(comunicado, ahora)
    if estado == Estado.ARCHIVADO:
        raise OperacionNoPermitida("Un comunicado archivado ya no se edita. Duplícalo para volver a enviarlo.")
    publicado = estado not in SIN_PUBLICAR
    if publicado and ({"accion", "notificar"} & datos.keys() or ("sede" in datos and es_general(cuenta))):
        raise OperacionNoPermitida("Ya se publicó: solo puedes cambiar su contenido y hasta cuándo se ve.")

    vigilados = (*CAMPOS_CONTENIDO, "sede_id", "notificar", "borrador", "fecha_publicacion")
    anteriores = {campo: getattr(comunicado, campo) for campo in vigilados}
    for campo in CAMPOS_CONTENIDO:
        if campo in datos:
            setattr(comunicado, campo, datos[campo])
    if "notificar" in datos:
        comunicado.notificar = datos["notificar"]
    if "sede" in datos and es_general(cuenta):
        comunicado.sede_id = _resolver_sede(cuenta, datos["sede"])
    if "accion" in datos:
        _aplicar_publicacion(comunicado, datos["accion"], datos.get("fecha_programada"), ahora)
    _validar_vigencia(comunicado, ahora)

    cambiados = [campo for campo in vigilados if getattr(comunicado, campo) != anteriores[campo]]
    if not cambiados:
        return comunicado
    comunicado.fecha_actualizacion = ahora
    comunicado.full_clean()
    comunicado.save()
    try:
        contenido = [NOMBRES_CAMPOS[c] for c in cambiados if c not in ("borrador", "fecha_publicacion")]
        if contenido:
            _registrar(TipoEvento.CAMBIO_COMUNICADO, cuenta, comunicado, f"Cambió: {', '.join(contenido)}")
        if {"borrador", "fecha_publicacion"} & set(cambiados):
            nuevo = estado_de(comunicado, ahora)
            if nuevo == Estado.BORRADOR:
                _registrar(TipoEvento.CAMBIO_COMUNICADO, cuenta, comunicado, "pasó a borrador")
            else:
                _registrar(TipoEvento.PUBLICACION_COMUNICADO, cuenta, comunicado, nuevo)
    except Exception:
        Comunicado.objects.filter(pk=comunicado.pk).update(**anteriores)
        raise
    return comunicado


def publicar(identificador, cuenta) -> Comunicado:
    """"Publicar ahora" desde el menú: un borrador o un programado sale en este momento."""
    ahora = timezone.now()
    comunicado = _obtener(identificador, cuenta)
    if estado_de(comunicado, ahora) not in SIN_PUBLICAR:
        raise OperacionNoPermitida("El comunicado ya se publicó.")
    anteriores = {"borrador": comunicado.borrador, "fecha_publicacion": comunicado.fecha_publicacion}
    comunicado.borrador, comunicado.fecha_publicacion, comunicado.fecha_actualizacion = False, ahora, ahora
    if comunicado.visible_hasta is not None and comunicado.visible_hasta <= ahora:
        comunicado.visible_hasta = None  # su fecha de fin ya pasó: se publica sin fin
    comunicado.save()
    try:
        _registrar(TipoEvento.PUBLICACION_COMUNICADO, cuenta, comunicado, Estado.PUBLICADO)
    except Exception:
        Comunicado.objects.filter(pk=comunicado.pk).update(**anteriores)
        raise
    return comunicado


def archivar(identificador, cuenta) -> Comunicado:
    """Retira un comunicado publicado (o finalizado): deja de verse en la web y la app del socio y queda su historial."""
    ahora = timezone.now()
    comunicado = _obtener(identificador, cuenta)
    estado = estado_de(comunicado, ahora)
    if estado == Estado.ARCHIVADO:
        return comunicado
    if estado in SIN_PUBLICAR:
        raise OperacionNoPermitida("Aún no se publicó: puedes editarlo o eliminarlo.")
    comunicado.archivado, comunicado.fecha_archivo = True, ahora
    comunicado.save(update_fields=["archivado", "fecha_archivo"])
    try:
        _registrar(TipoEvento.ARCHIVO_COMUNICADO, cuenta, comunicado, "archivado")
    except Exception:
        Comunicado.objects.filter(pk=comunicado.pk).update(archivado=False, fecha_archivo=None)
        raise
    return comunicado


def _copiar_foto(nombre: str) -> str:
    ruta = archivos.ruta_foto(nombre, CARPETA_FOTOS) if nombre else None
    if ruta is None:
        return ""
    copia = f"{secrets.token_hex(16)}.webp"
    shutil.copyfile(ruta, archivos.carpeta(CARPETA_FOTOS) / copia)
    return copia


def duplicar(identificador, cuenta) -> Comunicado:
    """Copia como borrador nuevo (con su imagen), para reenviar o reutilizar un comunicado."""
    original = _obtener(identificador, cuenta, para_cambiar=False)
    sufijo = " (copia)"
    copia = Comunicado(
        titulo=original.titulo[:LARGO_TITULO - len(sufijo)] + sufijo, mensaje=original.mensaje, tipo=original.tipo,
        notificar=original.notificar, autor_id=cuenta.pk,
        sede_id=original.sede_id if editable(original, cuenta) else _sede_de_alcance(cuenta),
        foto=_copiar_foto(original.foto),
    )
    copia.save()
    try:
        _registrar(TipoEvento.ALTA_COMUNICADO, cuenta, copia, Estado.BORRADOR)
    except Exception:
        archivos.borrar_foto(copia.foto, CARPETA_FOTOS)
        Comunicado.objects.filter(pk=copia.pk).delete()
        raise
    return copia


def eliminar(identificador, cuenta) -> None:
    """Solo lo que aún no se publicó; lo publicado se archiva."""
    comunicado = _obtener(identificador, cuenta)
    if estado_de(comunicado) not in SIN_PUBLICAR:
        raise OperacionNoPermitida("Ya se publicó: archívalo para retirarlo.")
    respaldo = {campo.attname: getattr(comunicado, campo.attname) for campo in Comunicado._meta.concrete_fields}
    comunicado.delete()
    try:
        _registrar(TipoEvento.ELIMINACION_COMUNICADO, cuenta, comunicado, "eliminado")
    except Exception:
        Comunicado.objects.create(**respaldo)
        raise
    archivos.borrar_foto(respaldo["foto"], CARPETA_FOTOS)


# Imagen
def cambiar_foto(identificador, archivo, cuenta) -> Comunicado:
    comunicado = _obtener(identificador, cuenta)
    if estado_de(comunicado) == Estado.ARCHIVADO:
        raise OperacionNoPermitida("Un comunicado archivado ya no se edita. Duplícalo para volver a enviarlo.")
    anterior = comunicado.foto
    comunicado.foto = archivos.guardar_foto(archivo, CARPETA_FOTOS)
    comunicado.fecha_actualizacion = timezone.now()
    comunicado.save(update_fields=["foto", "fecha_actualizacion"])
    try:
        _registrar(TipoEvento.CAMBIO_COMUNICADO, cuenta, comunicado, "Cambió: imagen")
    except Exception:
        archivos.borrar_foto(comunicado.foto, CARPETA_FOTOS)
        Comunicado.objects.filter(pk=comunicado.pk).update(foto=anterior)
        raise
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return comunicado


def quitar_foto(identificador, cuenta) -> Comunicado:
    comunicado = _obtener(identificador, cuenta)
    if not comunicado.foto:
        return comunicado
    anterior = comunicado.foto
    comunicado.foto = ""
    comunicado.save(update_fields=["foto"])
    _registrar(TipoEvento.CAMBIO_COMUNICADO, cuenta, comunicado, "Quitó la imagen")
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return comunicado


# Para Inicio
def recientes(sede_id) -> list[dict[str, Any]]:
    """Los últimos publicados (visibles ahora) para el bloque "Comunicados recientes" de Inicio."""
    ahora = timezone.now()
    comunicados = _filtrar_sede(Comunicado.objects.all(), sede_id).filter(_q_estado(Estado.PUBLICADO, ahora))
    return [
        {"titulo": c.titulo, "fecha": c.fecha_publicacion,
         "resumen": c.mensaje if len(c.mensaje) <= LARGO_RESUMEN else c.mensaje[:LARGO_RESUMEN].rstrip() + "…"}
        for c in comunicados.order_by("-fecha_publicacion")[:LIMITE_RECIENTES]
    ]
