"""
Catálogo de categorías y grupos musculares de las máquinas: la administración general lo mantiene desde el panel
sin desplegar (agrega, renombra, desactiva o elimina). Lo consulta todo administrador del gimnasio.

- El nombre no se repite dentro del tipo (sin importar tildes ni mayúsculas).
- Una opción desactivada no se ofrece en máquinas nuevas; las que ya la tienen la conservan.
- Solo se elimina si ninguna máquina la usa; si no, se desactiva. Siempre queda al menos una activa por tipo.
- Cada cambio queda en la bitácora. Sin transacciones: si la bitácora falla, se deshace a mano.
"""
import logging
from typing import Any

from django.db.models import Max, Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import DatoDuplicado, OperacionNoPermitida, RecursoNoEncontrado
from core.identificadores import extraer_codigo, slugificar

from maquinas.dominio.constantes import MAXIMO_OPCIONES, TipoOpcion
from maquinas.persistencia.models import Maquina, OpcionMaquina

registro = logging.getLogger("maquinas")

PLURALES = {TipoOpcion.CATEGORIA: "categorías", TipoOpcion.GRUPO_MUSCULAR: "grupos musculares"}


def _texto(opcion: OpcionMaquina) -> str:
    """"la categoría Cardio" o "el grupo muscular Pecho" (para la bitácora y los mensajes)."""
    articulo = "la" if opcion.tipo == TipoOpcion.CATEGORIA else "el"
    return f"{articulo} {TipoOpcion(opcion.tipo).label} {opcion.nombre}"


def _exigir_otra_activa(opcion: OpcionMaquina) -> None:
    """Siempre queda al menos una activa por tipo: si no, no se podría registrar ninguna máquina."""
    if not OpcionMaquina.objects.filter(tipo=opcion.tipo, activa=True).exclude(pk=opcion.pk).exists():
        raise OperacionNoPermitida(f"Debe quedar al menos una opción activa en {PLURALES[TipoOpcion(opcion.tipo)]}.")


def _obtener(identificador) -> OpcionMaquina:
    codigo = extraer_codigo(identificador)
    opcion = OpcionMaquina.objects.filter(codigo=codigo).first() if codigo else None
    if opcion is None:
        raise RecursoNoEncontrado("La opción no existe.")
    return opcion


def _validar_nombre_unico(tipo, nombre, excluir=None):
    opciones = OpcionMaquina.objects.filter(tipo=tipo, clave=slugificar(nombre))
    if excluir is not None:
        opciones = opciones.exclude(pk=excluir.pk)
    if opciones.exists():
        raise DatoDuplicado("nombre", f"Ya existe {'esa categoría' if tipo == TipoOpcion.CATEGORIA else 'ese grupo'}.")


def _filtro_uso(opcion: OpcionMaquina) -> Q:
    if opcion.tipo == TipoOpcion.CATEGORIA:
        return Q(categoria_id=opcion.pk)
    return Q(grupos_ids__contains=[opcion.pk])


def en_uso(opcion: OpcionMaquina) -> int:
    """Máquinas vigentes que la tienen."""
    return Maquina.objects.filter(_filtro_uso(opcion), eliminada=False).count()


def _ordenadas(tipo):
    return OpcionMaquina.objects.filter(tipo=tipo).order_by("orden", "nombre")


# Consulta
def listar() -> dict[str, list[dict[str, Any]]]:
    """Las dos listas para el panel de gestión, con cuántas máquinas usan cada opción."""
    def fila(opcion):
        return {"identificador": opcion.identificador, "nombre": opcion.nombre, "descripcion": opcion.descripcion,
                "activa": opcion.activa, "en_uso": en_uso(opcion)}

    return {
        "categorias": [fila(opcion) for opcion in _ordenadas(TipoOpcion.CATEGORIA)],
        "grupos_musculares": [fila(opcion) for opcion in _ordenadas(TipoOpcion.GRUPO_MUSCULAR)],
    }


def opciones(tipo) -> list[dict[str, Any]]:
    """Para filtros y formularios: todas, con "activa" (el formulario solo ofrece las activas)."""
    return [{"valor": o.identificador, "texto": o.nombre, "descripcion": o.descripcion, "activa": o.activa}
            for o in _ordenadas(tipo)]


def mapa(ids) -> dict:
    """pk → opción, en una sola consulta (para el serializer de máquinas)."""
    ids = [pk for pk in set(ids) if pk is not None]
    return {opcion.pk: opcion for opcion in OpcionMaquina.objects.filter(pk__in=ids)} if ids else {}


def resolver(identificador, tipo, campo: str, actuales=()) -> OpcionMaquina:
    """La opción elegida en el formulario: debe existir, ser del tipo y estar activa (o ser la que ya tenía)."""
    codigo = extraer_codigo(identificador or "")
    opcion = OpcionMaquina.objects.filter(codigo=codigo, tipo=tipo).first() if codigo else None
    if opcion is None:
        raise ValidationError({campo: ["Elige una opción de la lista."]})
    if not opcion.activa and opcion.pk not in actuales:
        raise ValidationError({campo: [f"{opcion.nombre} está desactivada; elige otra."]})
    return opcion


def buscar(identificador, tipo):
    """Para filtrar la lista: la opción aunque esté desactivada, o RecursoNoEncontrado."""
    codigo = extraer_codigo(identificador or "")
    opcion = OpcionMaquina.objects.filter(codigo=codigo, tipo=tipo).first() if codigo else None
    if opcion is None:
        raise RecursoNoEncontrado("La opción no existe.")
    return opcion


# Gestión (solo la administración general)
def crear(datos: dict[str, Any], cuenta) -> OpcionMaquina:
    tipo = datos["tipo"]
    if OpcionMaquina.objects.filter(tipo=tipo).count() >= MAXIMO_OPCIONES:
        raise OperacionNoPermitida(f"Ya hay {MAXIMO_OPCIONES} {PLURALES[TipoOpcion(tipo)]}: desactiva o elimina "
                                   "alguna antes de agregar otra.")
    _validar_nombre_unico(tipo, datos["nombre"])
    ultimo = OpcionMaquina.objects.filter(tipo=tipo).aggregate(maximo=Max("orden"))["maximo"] or 0
    opcion = OpcionMaquina(tipo=tipo, nombre=datos["nombre"], clave=slugificar(datos["nombre"]),
                           descripcion=datos.get("descripcion", ""), orden=ultimo + 1)
    opcion.full_clean()
    opcion.save()
    try:
        bitacora.registrar(TipoEvento.ALTA_OPCION_MAQUINA, cuenta, opcion.codigo, "", _texto(opcion))
    except Exception:
        OpcionMaquina.objects.filter(pk=opcion.pk).delete()
        raise
    registro.info("Nueva opción de máquina %s (%s) por %s", opcion.codigo, tipo, cuenta.codigo)
    return opcion


def editar(identificador, datos: dict[str, Any], cuenta) -> OpcionMaquina:
    """Renombra, cambia la descripción o activa/desactiva. Las máquinas que la tienen ven el nombre nuevo."""
    opcion = _obtener(identificador)
    anteriores = {"nombre": opcion.nombre, "clave": opcion.clave, "descripcion": opcion.descripcion,
                  "activa": opcion.activa}
    if "nombre" in datos and datos["nombre"] != opcion.nombre:
        _validar_nombre_unico(opcion.tipo, datos["nombre"], excluir=opcion)
        opcion.nombre, opcion.clave = datos["nombre"], slugificar(datos["nombre"])
    if "descripcion" in datos:
        opcion.descripcion = datos["descripcion"]
    if "activa" in datos and datos["activa"] != opcion.activa:
        if not datos["activa"]:
            _exigir_otra_activa(opcion)
        opcion.activa = datos["activa"]
    cambios = [campo for campo in ("nombre", "descripcion", "activa") if getattr(opcion, campo) != anteriores[campo]]
    if not cambios:
        return opcion
    opcion.fecha_actualizacion = timezone.now()
    opcion.full_clean()
    opcion.save()
    if cambios == ["activa"]:
        accion = "activada" if opcion.activa else "desactivada"
    else:
        accion = f"renombrada a {opcion.nombre}" if "nombre" in cambios else "descripción actualizada"
    try:
        bitacora.registrar(TipoEvento.CAMBIO_OPCION_MAQUINA, cuenta, opcion.codigo, anteriores["nombre"],
                           f"{_texto(opcion)}: {accion}")
    except Exception:
        OpcionMaquina.objects.filter(pk=opcion.pk).update(**anteriores)
        raise
    return opcion


def eliminar(identificador, cuenta) -> None:
    """Solo si ninguna máquina vigente la usa (las eliminadas guardan su historial en la bitácora)."""
    opcion = _obtener(identificador)
    usadas = en_uso(opcion)
    if usadas:
        raise OperacionNoPermitida(f"{opcion.nombre} está en {usadas} máquina(s). Desactívala para que no se use en "
                                   "máquinas nuevas.")
    if opcion.activa:
        _exigir_otra_activa(opcion)
    texto = _texto(opcion)
    respaldo = {campo.attname: getattr(opcion, campo.attname) for campo in OpcionMaquina._meta.concrete_fields}
    opcion.delete()
    try:
        bitacora.registrar(TipoEvento.ELIMINACION_OPCION_MAQUINA, cuenta, respaldo["codigo"], texto, "eliminada")
    except Exception:
        OpcionMaquina.objects.create(**respaldo)
        raise
