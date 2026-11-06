"""
Máquinas de cada sede (HU-014, HU-015 y HU-019): alta con su QR, edición, estado operativo, foto y baja.

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- Alcance por sede (HU-006): la administración general ve y gestiona todas; un administrador de sede, solo las de
  su sede, y las registra en ella. Una sede inactiva no recibe máquinas nuevas (CA-010.2).
- El código y el número de serie no se repiten entre las máquinas vigentes (CA-015.2).
- Al guardar se genera un token único para su QR (CA-015.3); el QR se descarga como imagen para imprimirlo.
- Solo una máquina operativa está disponible para el socio y para las rutinas (HU-019, HU-020, HU-023).
- La categoría y los grupos musculares salen del catálogo editable (catalogo.py); el impacto es fijo.
- Sin transacciones en MongoDB: si un paso falla se deshace lo anterior a mano.
"""
import logging
import math
from datetime import timedelta
from io import BytesIO
from typing import Any

import segno
from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora import services as bitacora
from bitacora.models import RegistroBitacora, TipoEvento
from core.excepciones import DatoDuplicado, OperacionNoPermitida, RecursoNoEncontrado, SinPermiso
from core.identificadores import extraer_codigo
from cuenta.alcance import es_general
from sedes import archivos
from sedes import services as sedes
from sedes.models import Sede
from socios import fechas

from . import catalogo
from .constantes import (
    CARPETA_FOTOS, DESCRIPCION_IMPACTO, MAXIMO_SECUNDARIOS, PREFIJO_QR, TAMANOS_PAGINA, Estado, Impacto, TipoOpcion,
)
from .models import Maquina

registro = logging.getLogger("maquinas")

CAMPOS_DATOS = ("nombre", "codigo_equipo", "numero_serie", "marca", "impacto")
CAMPOS_CLASIFICACION = ("categoria_id", "grupo_principal_id", "grupos_secundarios_ids")
NOMBRES_CAMPOS = {"nombre": "nombre", "codigo_equipo": "código", "numero_serie": "número de serie", "marca": "marca",
                  "impacto": "impacto", "categoria_id": "categoría", "grupo_principal_id": "grupo principal",
                  "grupos_secundarios_ids": "grupos secundarios", "sede_id": "sede"}
MENSAJE_SIN_SEDES = "Aún no hay sedes activas. Primero registra una sede en Sedes."
LIMITE_HISTORIAL = 50
MESES_SERIE = 6
TEXTOS_HISTORIAL = {
    TipoEvento.ALTA_MAQUINA: lambda r: "Registró la máquina",
    TipoEvento.CAMBIO_DATOS_MAQUINA: lambda r: r.valor_nuevo.replace("Cambió:", "Actualizó"),
    TipoEvento.CAMBIO_ESTADO_MAQUINA: lambda r: f"Cambió el estado a {r.valor_nuevo}",
    TipoEvento.CAMBIO_FOTO_MAQUINA: lambda r: "Quitó la foto" if r.valor_nuevo == "sin foto" else "Cambió la foto",
}


# Utilidades internas
def _sede_de_alcance(cuenta):
    """None si la cuenta ve todas las sedes; si no, el id de su sede."""
    return None if es_general(cuenta) else cuenta.sede_id


def _vigentes():
    return Maquina.objects.filter(eliminada=False)


def _de_alcance(cuenta):
    sede_id = _sede_de_alcance(cuenta)
    return _vigentes() if sede_id is None else _vigentes().filter(sede_id=sede_id)


def _obtener(identificador, cuenta) -> Maquina:
    codigo = extraer_codigo(identificador)
    maquina = _vigentes().filter(codigo=codigo).first() if codigo else None
    if maquina is None:
        raise RecursoNoEncontrado("La máquina no existe.")
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None and maquina.sede_id != sede_id:
        raise SinPermiso()
    return maquina


def _resolver_sede(cuenta, identificador_sede) -> Sede:
    """General: la sede que elige (activa). De sede: siempre la suya, y debe estar activa."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None:
        sede = Sede.objects.filter(pk=sede_id, eliminada=False, activa=True).first()
        if sede is None:
            raise OperacionNoPermitida("Tu sede está inactiva: no se pueden registrar máquinas en ella.")
        if identificador_sede and extraer_codigo(identificador_sede) != sede.codigo:
            raise SinPermiso("Solo puedes registrar máquinas en tu sede.")
        return sede
    if not identificador_sede:
        raise ValidationError({"sede": ["Elige la sede." if sedes.hay_sedes_activas() else MENSAJE_SIN_SEDES]})
    return sedes.sede_asignable(identificador_sede)


def _validar_unicos(codigo_equipo=None, numero_serie=None, excluir=None):
    maquinas = _vigentes()
    if excluir is not None:
        maquinas = maquinas.exclude(pk=excluir.pk)
    if codigo_equipo and maquinas.filter(codigo_equipo=codigo_equipo).exists():
        raise DatoDuplicado("codigo_equipo", "Ya hay una máquina con este código.")
    if numero_serie and maquinas.filter(numero_serie=numero_serie).exists():
        raise DatoDuplicado("numero_serie", "Ya hay una máquina con este número de serie.")


def _texto_estado(estado: str) -> str:
    return Estado(estado).label.lower()


def _clasificar(maquina: Maquina, datos: dict[str, Any]) -> None:
    """
    Aplica categoría, grupo principal y secundarios elegidos. Deben estar activos, salvo los que la máquina ya tenía
    (si se desactivó una opción, la máquina la conserva hasta que se cambie).
    """
    actuales = {maquina.categoria_id, maquina.grupo_principal_id, *maquina.grupos_secundarios_ids}
    if "categoria" in datos:
        maquina.categoria_id = catalogo.resolver(datos["categoria"], TipoOpcion.CATEGORIA, "categoria", actuales).pk
    if "grupo_principal" in datos:
        maquina.grupo_principal_id = catalogo.resolver(
            datos["grupo_principal"], TipoOpcion.GRUPO_MUSCULAR, "grupo_principal", actuales).pk
    if "grupos_secundarios" in datos:
        secundarios = []
        for identificador in datos["grupos_secundarios"]:
            pk = catalogo.resolver(identificador, TipoOpcion.GRUPO_MUSCULAR, "grupos_secundarios", actuales).pk
            if pk not in secundarios:
                secundarios.append(pk)
        maquina.grupos_secundarios_ids = secundarios
    # El principal no se repite como secundario
    maquina.grupos_secundarios_ids = [pk for pk in maquina.grupos_secundarios_ids if pk != maquina.grupo_principal_id]
    if len(maquina.grupos_secundarios_ids) > MAXIMO_SECUNDARIOS:
        raise ValidationError({"grupos_secundarios": [f"Elige hasta {MAXIMO_SECUNDARIOS} grupos secundarios."]})


def sede_de_consulta(cuenta, identificador_sede):
    """De sede: siempre la suya. General: la elegida o, sin elegir, None (todas)."""
    sede_id = _sede_de_alcance(cuenta)
    if sede_id is not None or not identificador_sede:
        return sede_id
    codigo = extraer_codigo(identificador_sede)
    sede = Sede.objects.filter(codigo=codigo, eliminada=False).first() if codigo else None
    if sede is None:
        raise RecursoNoEncontrado("La sede no existe.")
    return sede.pk


def contexto(maquinas) -> dict[str, Any]:
    """Las sedes y las opciones del catálogo de las máquinas, en una consulta cada una (para el serializer)."""
    sedes_ids = {maquina.sede_id for maquina in maquinas}
    opciones = [pk for m in maquinas for pk in (m.categoria_id, m.grupo_principal_id, *m.grupos_secundarios_ids)]
    return {
        "sedes": {sede.pk: sede for sede in Sede.objects.filter(pk__in=list(sedes_ids))} if sedes_ids else {},
        "opciones": catalogo.mapa(opciones),
    }


# Consulta
def consultar(cuenta, filtros: dict[str, Any]) -> dict[str, Any]:
    """Página de máquinas con filtros, ordenadas por nombre."""
    maquinas = _de_alcance(cuenta)
    sede_id = sede_de_consulta(cuenta, filtros.get("sede"))
    if sede_id is not None:
        maquinas = maquinas.filter(sede_id=sede_id)
    if filtros.get("estado"):
        maquinas = maquinas.filter(estado=filtros["estado"])
    if filtros.get("categoria"):
        maquinas = maquinas.filter(categoria_id=catalogo.buscar(filtros["categoria"], TipoOpcion.CATEGORIA).pk)
    if filtros.get("grupo"):
        grupo = catalogo.buscar(filtros["grupo"], TipoOpcion.GRUPO_MUSCULAR).pk
        maquinas = maquinas.filter(Q(grupo_principal_id=grupo) | Q(grupos_secundarios_ids__contains=[grupo]))
    for palabra in filtros.get("busqueda", "").split():
        maquinas = maquinas.filter(
            Q(nombre__icontains=palabra) | Q(codigo_equipo__icontains=palabra) | Q(numero_serie__icontains=palabra)
            | Q(marca__icontains=palabra)
        )
    por_pagina = filtros.get("por_pagina") or TAMANOS_PAGINA[0]
    total = maquinas.count()
    paginas = max(1, math.ceil(total / por_pagina))
    pagina = min(filtros.get("pagina", 1), paginas)
    inicio = (pagina - 1) * por_pagina
    resultados = list(maquinas.order_by("nombre", "codigo_equipo")[inicio: inicio + por_pagina])
    return {"resultados": resultados, "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
            "desde": inicio + 1 if total else 0, "hasta": inicio + len(resultados)}


def resumen(cuenta, identificador_sede=None) -> dict[str, Any]:
    """Tarjetas: total y cuántas hay en cada estado (% del total), y los catálogos de filtros y formulario."""
    sede_id = sede_de_consulta(cuenta, identificador_sede)
    maquinas = _vigentes() if sede_id is None else _vigentes().filter(sede_id=sede_id)
    total = maquinas.count()
    por_estado = {estado: maquinas.filter(estado=estado).count() for estado in Estado.values}
    if sede_id is None:
        alcance = "En todas las sedes"
    else:
        sede = Sede.objects.filter(pk=sede_id).first()
        alcance = f"En {sede.nombre}" if sede else "En tu sede"
    return {
        "total": total,
        "alcance": alcance,
        "estados": [
            {"valor": estado, "texto": Estado(estado).label, "total": cantidad,
             "porcentaje": round(cantidad * 100 / total, 1) if total else 0}
            for estado, cantidad in por_estado.items()
        ],
        "opciones": {
            "categorias": catalogo.opciones(TipoOpcion.CATEGORIA),
            "grupos_musculares": catalogo.opciones(TipoOpcion.GRUPO_MUSCULAR),
            "impactos": [{"valor": v, "texto": t, "descripcion": DESCRIPCION_IMPACTO[Impacto(v)]}
                         for v, t in Impacto.choices],
            "estados": [{"valor": v, "texto": t} for v, t in Estado.choices],
            "maximo_secundarios": MAXIMO_SECUNDARIOS,
        },
    }


def obtener(identificador, cuenta) -> Maquina:
    return _obtener(identificador, cuenta)


def historial(identificador, cuenta) -> list[dict[str, Any]]:
    """Cambios de la máquina en la bitácora, del más nuevo al más antiguo."""
    maquina = _obtener(identificador, cuenta)
    registros = RegistroBitacora.objects.filter(
        afectado=maquina.codigo, tipo__in=list(TEXTOS_HISTORIAL)
    ).order_by("-fecha")[:LIMITE_HISTORIAL]
    return [
        {"fecha": r.fecha, "responsable": r.realizado_por_nombre, "accion": TEXTOS_HISTORIAL[TipoEvento(r.tipo)](r)}
        for r in registros
    ]


def qr_png(identificador, cuenta) -> tuple[bytes, str]:
    """Imagen PNG del QR de la máquina para imprimir, y el nombre del archivo."""
    maquina = _obtener(identificador, cuenta)
    salida = BytesIO()
    segno.make(f"{PREFIJO_QR}{maquina.qr_token}", error="m").save(salida, kind="png", scale=12, border=4)
    return salida.getvalue(), f"qr-{maquina.codigo_equipo.lower()}.png"


# Alta (HU-015)
def crear(datos: dict[str, Any], cuenta) -> Maquina:
    sede = _resolver_sede(cuenta, datos.get("sede"))
    _validar_unicos(datos["codigo_equipo"], datos["numero_serie"])
    maquina = Maquina(
        **{campo: datos[campo] for campo in CAMPOS_DATOS if campo in datos},
        sede_id=sede.pk, estado=datos.get("estado", Estado.OPERATIVA),
    )
    _clasificar(maquina, datos)
    maquina.full_clean()
    maquina.save()
    try:
        bitacora.registrar(TipoEvento.ALTA_MAQUINA, cuenta, maquina.codigo, "",
                           f"{maquina.nombre} ({maquina.codigo_equipo}) · {_texto_estado(maquina.estado)}")
    except Exception:
        Maquina.objects.filter(pk=maquina.pk).delete()  # sin transacciones: no queda una máquina sin registro
        registro.exception("No se pudo registrar en la bitácora el alta de la máquina %s; se deshizo", maquina.codigo)
        raise
    registro.info("Alta de la máquina %s en la sede %s (por %s)", maquina.codigo, sede.codigo, cuenta.codigo)
    return maquina


# Edición
def editar(identificador, datos: dict[str, Any], cuenta) -> Maquina:
    maquina = _obtener(identificador, cuenta)
    anteriores = {campo: getattr(maquina, campo) for campo in (*CAMPOS_DATOS, *CAMPOS_CLASIFICACION, "sede_id")}
    anteriores["grupos_secundarios_ids"] = list(maquina.grupos_secundarios_ids)
    _validar_unicos(
        datos.get("codigo_equipo") if datos.get("codigo_equipo") != maquina.codigo_equipo else None,
        datos.get("numero_serie") if datos.get("numero_serie") != maquina.numero_serie else None,
        excluir=maquina,
    )
    if datos.get("sede"):
        actual = Sede.objects.filter(pk=maquina.sede_id).first()
        if actual is None or extraer_codigo(datos["sede"]) != actual.codigo:
            if _sede_de_alcance(cuenta) is not None:
                raise SinPermiso("Solo la administración general cambia la sede de una máquina.")
            maquina.sede_id = sedes.sede_asignable(datos["sede"]).pk
    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(maquina, campo, datos[campo])
    _clasificar(maquina, datos)
    cambiados = [campo for campo in anteriores if getattr(maquina, campo) != anteriores[campo]]
    if not cambiados:
        return maquina
    maquina.fecha_actualizacion = timezone.now()
    maquina.full_clean()
    maquina.save()
    try:
        nombres = ", ".join(NOMBRES_CAMPOS[campo] for campo in cambiados)
        bitacora.registrar(TipoEvento.CAMBIO_DATOS_MAQUINA, cuenta, maquina.codigo, maquina.codigo_equipo,
                           f"Cambió: {nombres}")
    except Exception:
        Maquina.objects.filter(pk=maquina.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio de la máquina %s; se deshizo",
                           maquina.codigo)
        raise
    return maquina


# Estado operativo (HU-019)
def cambiar_estado(identificador, estado: str, cuenta) -> Maquina:
    """Fuera de servicio o en mantenimiento: deja de estar disponible para el socio y para las rutinas nuevas."""
    maquina = _obtener(identificador, cuenta)
    if maquina.estado == estado:
        return maquina
    anterior, fecha_anterior = maquina.estado, maquina.fecha_estado
    maquina.estado = estado
    maquina.fecha_estado = maquina.fecha_actualizacion = timezone.now()
    maquina.save(update_fields=["estado", "fecha_estado", "fecha_actualizacion"])
    try:
        bitacora.registrar(TipoEvento.CAMBIO_ESTADO_MAQUINA, cuenta, maquina.codigo, _texto_estado(anterior),
                           _texto_estado(estado))
    except Exception:
        Maquina.objects.filter(pk=maquina.pk).update(estado=anterior, fecha_estado=fecha_anterior)
        raise
    registro.info("Máquina %s: %s -> %s (por %s)", maquina.codigo, anterior, estado, cuenta.codigo)
    return maquina


# Baja
def eliminar(identificador, cuenta) -> None:
    """Para una máquina registrada por error o dada de baja: sale de la lista y libera su código y su serie."""
    maquina = _obtener(identificador, cuenta)
    maquina.eliminada = True
    maquina.fecha_eliminacion = timezone.now()
    maquina.save(update_fields=["eliminada", "fecha_eliminacion"])
    try:
        bitacora.registrar(TipoEvento.ELIMINACION_MAQUINA, cuenta, maquina.codigo,
                           f"{maquina.nombre} ({maquina.codigo_equipo})", "eliminada")
    except Exception:
        Maquina.objects.filter(pk=maquina.pk).update(eliminada=False, fecha_eliminacion=None)
        raise


# Foto
def cambiar_foto(identificador, archivo, cuenta) -> Maquina:
    maquina = _obtener(identificador, cuenta)
    anterior = maquina.foto
    maquina.foto = archivos.guardar_foto(archivo, CARPETA_FOTOS)
    maquina.fecha_actualizacion = timezone.now()
    maquina.save(update_fields=["foto", "fecha_actualizacion"])
    try:
        bitacora.registrar(TipoEvento.CAMBIO_FOTO_MAQUINA, cuenta, maquina.codigo,
                           "foto anterior" if anterior else "", "foto nueva")
    except Exception:
        archivos.borrar_foto(maquina.foto, CARPETA_FOTOS)
        Maquina.objects.filter(pk=maquina.pk).update(foto=anterior)
        raise
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return maquina


def quitar_foto(identificador, cuenta) -> Maquina:
    maquina = _obtener(identificador, cuenta)
    if not maquina.foto:
        return maquina
    anterior = maquina.foto
    maquina.foto = ""
    maquina.save(update_fields=["foto"])
    bitacora.registrar(TipoEvento.CAMBIO_FOTO_MAQUINA, cuenta, maquina.codigo, "foto anterior", "sin foto")
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return maquina


# Para Sedes e Inicio
def maquinas_en_sede(sede) -> int:
    return _vigentes().filter(sede_id=sede.pk).count()


def indicadores(sede_id) -> dict[str, Any]:
    """Bloque "Máquinas" de Inicio: total, variación frente al mes anterior y serie de 6 meses; y en mantenimiento."""
    maquinas = Maquina.objects.all() if sede_id is None else Maquina.objects.filter(sede_id=sede_id)
    hoy = fechas.hoy()
    filas = list(maquinas.values_list("fecha_creacion", "eliminada", "fecha_eliminacion", "estado"))

    def vigentes_al(dia) -> int:
        """Máquinas registradas hasta ese día y no eliminadas a esa fecha."""
        def dada_de_baja(eliminada, fecha_baja) -> bool:
            return bool(eliminada and fecha_baja and fechas.fecha_local(fecha_baja) <= dia)

        return sum(
            1 for creada, eliminada, fecha_baja, _ in filas
            if fechas.fecha_local(creada) <= dia and not dada_de_baja(eliminada, fecha_baja)
        )

    # Último día de cada uno de los últimos meses (el actual, hoy)
    cortes = [
        min(fechas.inicio_de_mes(hoy, atras - 1) - timedelta(days=1), hoy) for atras in range(MESES_SERIE - 1, -1, -1)
    ]
    serie = [vigentes_al(dia) for dia in cortes]
    total, anterior = serie[-1], serie[-2]
    return {
        "maquinas": {"total": total, "variacion": round((total - anterior) * 100 / anterior) if anterior else None,
                     "serie": serie},
        "en_mantenimiento": sum(1 for _, eliminada, _, estado in filas
                                if not eliminada and estado == Estado.MANTENIMIENTO),
    }
