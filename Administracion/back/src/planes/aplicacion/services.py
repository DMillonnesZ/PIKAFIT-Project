"""
Catálogo de planes de membresía (HU-057): nombre, duración (días o meses), precio, beneficios y la tarjeta que ve el
socio (tema de color, imagen de fondo, icono, insignia y nota) que mantiene el administrador.

No conoce HTTP: recibe datos validados y lanza excepciones de dominio. Cada cambio queda en la bitácora.
- El nombre no se repite entre los planes vigentes.
- Cambiar el precio o la duración no altera las membresías ya registradas (guardan su propia copia).
- Un plan inactivo no se ofrece para membresías nuevas; las vigentes siguen hasta su fecha de fin.
- Eliminar solo quita de la lista un plan creado por error: si ya tiene membresías, se desactiva en su lugar.
"""
import logging
from typing import Any

from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from core.excepciones import DatoDuplicado, OperacionNoPermitida, RecursoNoEncontrado
from core.identificadores import extraer_codigo
from sedes.persistencia import archivos

from planes.dominio import textos
from planes.persistencia.models import Plan
from planes.api.serializers import validar_duracion

registro = logging.getLogger("planes")

MUESTRA_SOCIOS = 12  # socios con nombre en el detalle; el resto se cuenta
CAMPOS_DATOS = ("nombre", "descripcion", "duracion", "unidad_duracion", "precio", "beneficios", "tema", "insignia",
                "nota")
NOMBRES_CAMPOS = {"nombre": "nombre", "descripcion": "descripción", "duracion": "duración",
                  "unidad_duracion": "duración", "precio": "precio", "beneficios": "beneficios", "tema": "color",
                  "insignia": "insignia", "nota": "nota"}
TEXTOS_IMAGEN = {"foto nueva": "Cambió la imagen de fondo", "sin foto": "Quitó la imagen de fondo",
                 "icono nuevo": "Cambió el icono", "sin icono": "Quitó el icono"}
MENSAJE_SIN_PLANES = "Aún no hay planes activos. Primero crea uno en Planes."
CARPETA_FOTOS = "planes"
LIMITE_HISTORIAL = 50
TEXTOS_HISTORIAL = {
    TipoEvento.ALTA_PLAN: lambda r: "Creó el plan",
    TipoEvento.CAMBIO_DATOS_PLAN: lambda r: r.valor_nuevo.replace("Cambió:", "Actualizó") or "Actualizó el plan",
    TipoEvento.CAMBIO_FOTO_PLAN: lambda r: TEXTOS_IMAGEN.get(r.valor_nuevo, "Cambió la imagen"),
    TipoEvento.DESACTIVACION_PLAN: lambda r: "Desactivó el plan",
    TipoEvento.REACTIVACION_PLAN: lambda r: "Reactivó el plan",
}


# Utilidades internas
def _vigentes():
    return Plan.objects.filter(eliminado=False)


def _obtener(identificador) -> Plan:
    codigo = extraer_codigo(identificador)
    plan = _vigentes().filter(codigo=codigo).first() if codigo else None
    if plan is None:
        raise RecursoNoEncontrado("El plan no existe.")
    return plan


def _validar_nombre_unico(nombre, excluir=None):
    planes = _vigentes().filter(nombre__iexact=nombre.strip())
    if excluir is not None:
        planes = planes.exclude(pk=excluir.pk)
    if planes.exists():
        raise DatoDuplicado("nombre", "Ya existe un plan con este nombre.")


def _describir(plan: Plan) -> str:
    return f"{plan.nombre} · {plan.duracion_texto} · {textos.soles(plan.precio)}"


def _en_dias(plan: Plan) -> int:
    """Para ordenar: un mes cuenta como 30 días."""
    return plan.duracion if plan.unidad_duracion == textos.DIAS else plan.duracion * 30


# Consulta (todo el personal del gimnasio)
def listar(filtros: dict[str, Any] | None = None) -> list[Plan]:
    """
    Activos primero, luego por duración y nombre. Filtros: busqueda (nombre o descripción), estado (activo o
    inactivo) y tipo (mensual, anual, diario…).
    """
    filtros = filtros or {}
    planes = _vigentes()
    for palabra in filtros.get("busqueda", "").split():
        planes = planes.filter(Q(nombre__icontains=palabra) | Q(descripcion__icontains=palabra))
    if filtros.get("estado"):
        planes = planes.filter(activo=filtros["estado"] == "activo")
    lista = [plan for plan in planes if not filtros.get("tipo") or plan.tipo[0] == filtros["tipo"]]
    return sorted(lista, key=lambda plan: (not plan.activo, _en_dias(plan), plan.nombre.lower()))


def obtener(identificador) -> Plan:
    return _obtener(identificador)


def socios_por_plan(planes, sede_id=None) -> dict[Any, int]:
    """Socios activos cuya membresía actual (vigente o por iniciar) es de cada plan, en una sola consulta."""
    from socios.persistencia.models import Socio  # import tardío: socios usa planes

    claves = [plan.pk for plan in planes]
    conteo: dict[Any, int] = dict.fromkeys(claves, 0)
    socios = Socio.objects.filter(plan_id__in=claves, activo=True, fecha_fin__gte=timezone.localdate())
    if sede_id is not None:
        socios = socios.filter(sede_id=sede_id)
    for plan_id in socios.values_list("plan_id", flat=True):
        conteo[plan_id] = conteo.get(plan_id, 0) + 1
    return conteo


def socios_del_plan(plan, sede_id=None, limite=MUESTRA_SOCIOS) -> list[dict[str, str]]:
    """
    Los socios activos con este plan vigente o por iniciar, los que empezaron más recientemente primero (para los
    avatares del detalle). Solo una muestra: el total ya llega en socios_por_plan.
    """
    from socios.persistencia.models import Socio  # import tardío: socios usa planes

    socios = Socio.objects.filter(plan_id=plan.pk, activo=True, fecha_fin__gte=timezone.localdate())
    if sede_id is not None:
        socios = socios.filter(sede_id=sede_id)
    return [{"identificador": socio.identificador, "nombre": socio.nombre_completo}
            for socio in socios.order_by("-fecha_inicio", "apellidos")[:limite]]


def historial(identificador) -> list[dict[str, Any]]:
    """Cambios del plan en la bitácora, del más nuevo al más antiguo."""
    plan = _obtener(identificador)
    registros = RegistroBitacora.objects.filter(
        afectado=plan.codigo, tipo__in=list(TEXTOS_HISTORIAL)
    ).order_by("-fecha")[:LIMITE_HISTORIAL]
    return [
        {"fecha": r.fecha, "responsable": r.realizado_por_nombre, "accion": TEXTOS_HISTORIAL[TipoEvento(r.tipo)](r)}
        for r in registros
    ]


def activos() -> int:
    return _vigentes().filter(activo=True).count()


# Alta y edición (solo la gerencia general)
def crear(datos: dict[str, Any], cuenta) -> Plan:
    _validar_nombre_unico(datos["nombre"])
    plan = Plan(**{campo: datos[campo] for campo in CAMPOS_DATOS if campo in datos})
    plan.full_clean()
    plan.save()
    try:
        bitacora.registrar(TipoEvento.ALTA_PLAN, cuenta, plan.codigo, "", _describir(plan))
    except Exception:
        Plan.objects.filter(pk=plan.pk).delete()  # sin transacciones: no queda un plan sin registro (RNF-10)
        registro.exception("No se pudo registrar en la bitácora el alta del plan %s; se deshizo", plan.codigo)
        raise
    registro.info("Alta del plan %s (por %s)", plan.codigo, cuenta.codigo)
    return plan


def editar(identificador, datos: dict[str, Any], cuenta) -> Plan:
    plan = _obtener(identificador)
    if "nombre" in datos and datos["nombre"].lower() != plan.nombre.lower():
        _validar_nombre_unico(datos["nombre"], excluir=plan)
    anteriores = {campo: getattr(plan, campo) for campo in CAMPOS_DATOS}
    antes = _describir(plan)
    for campo in CAMPOS_DATOS:
        if campo in datos:
            setattr(plan, campo, datos[campo])
    cambiados = [campo for campo in CAMPOS_DATOS if getattr(plan, campo) != anteriores[campo]]
    if not cambiados:
        return plan
    validar_duracion(plan.duracion, plan.unidad_duracion)
    plan.fecha_actualizacion = timezone.now()
    plan.full_clean()
    plan.save()
    try:
        nombres = ", ".join(dict.fromkeys(NOMBRES_CAMPOS[campo] for campo in cambiados))
        bitacora.registrar(TipoEvento.CAMBIO_DATOS_PLAN, cuenta, plan.codigo, antes, f"Cambió: {nombres}")
    except Exception:
        Plan.objects.filter(pk=plan.pk).update(**anteriores)
        registro.exception("No se pudo registrar en la bitácora el cambio del plan %s; se deshizo", plan.codigo)
        raise
    return plan


def cambiar_estado(identificador, activo: bool, cuenta) -> Plan:
    """Un plan inactivo no se ofrece para membresías nuevas; las ya registradas siguen hasta su fecha de fin."""
    plan = _obtener(identificador)
    if plan.activo == activo:
        return plan
    plan.activo = activo
    plan.fecha_actualizacion = timezone.now()
    plan.save(update_fields=["activo", "fecha_actualizacion"])
    try:
        tipo = TipoEvento.REACTIVACION_PLAN if activo else TipoEvento.DESACTIVACION_PLAN
        anterior, nuevo = ("inactivo", "activo") if activo else ("activo", "inactivo")
        bitacora.registrar(tipo, cuenta, plan.codigo, anterior, nuevo)
    except Exception:
        Plan.objects.filter(pk=plan.pk).update(activo=not activo)
        raise
    return plan


def eliminar(identificador, cuenta) -> None:
    """Para un plan creado por error. Con membresías registradas se rechaza: se desactiva en su lugar."""
    from socios.persistencia.models import Membresia  # import tardío: socios usa planes

    plan = _obtener(identificador)
    if Membresia.objects.filter(plan_id=plan.pk).exists():
        raise OperacionNoPermitida(
            "Este plan ya tiene membresías registradas. Desactívalo para que no se ofrezca a socios nuevos."
        )
    plan.eliminado = True
    plan.activo = False
    plan.fecha_eliminacion = timezone.now()
    plan.save(update_fields=["eliminado", "activo", "fecha_eliminacion"])
    try:
        bitacora.registrar(TipoEvento.ELIMINACION_PLAN, cuenta, plan.codigo, plan.nombre, "eliminado")
    except Exception:
        Plan.objects.filter(pk=plan.pk).update(eliminado=False, activo=True, fecha_eliminacion=None)
        raise
    registro.info("Plan %s eliminado de la lista (por %s)", plan.codigo, cuenta.codigo)


# Imágenes de la tarjeta: la "foto" es el fondo; el icono va con fondo transparente
def _cambiar_imagen(identificador, archivo, cuenta, campo: str) -> Plan:
    plan = _obtener(identificador)
    anterior = getattr(plan, campo)
    guardar = archivos.guardar_foto if campo == "foto" else archivos.guardar_icono
    setattr(plan, campo, guardar(archivo, CARPETA_FOTOS))
    plan.fecha_actualizacion = timezone.now()
    plan.save(update_fields=[campo, "fecha_actualizacion"])
    try:
        bitacora.registrar(TipoEvento.CAMBIO_FOTO_PLAN, cuenta, plan.codigo, f"{campo} anterior" if anterior else "",
                           "foto nueva" if campo == "foto" else "icono nuevo")
    except Exception:
        archivos.borrar_foto(getattr(plan, campo), CARPETA_FOTOS)
        Plan.objects.filter(pk=plan.pk).update(**{campo: anterior})
        raise
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return plan


def _quitar_imagen(identificador, cuenta, campo: str) -> Plan:
    plan = _obtener(identificador)
    anterior = getattr(plan, campo)
    if not anterior:
        return plan
    setattr(plan, campo, "")
    plan.save(update_fields=[campo])
    bitacora.registrar(TipoEvento.CAMBIO_FOTO_PLAN, cuenta, plan.codigo, f"{campo} anterior",
                       "sin foto" if campo == "foto" else "sin icono")
    archivos.borrar_foto(anterior, CARPETA_FOTOS)
    return plan


def cambiar_foto(identificador, archivo, cuenta) -> Plan:
    return _cambiar_imagen(identificador, archivo, cuenta, "foto")


def quitar_foto(identificador, cuenta) -> Plan:
    return _quitar_imagen(identificador, cuenta, "foto")


def cambiar_icono(identificador, archivo, cuenta) -> Plan:
    return _cambiar_imagen(identificador, archivo, cuenta, "icono")


def quitar_icono(identificador, cuenta) -> Plan:
    return _quitar_imagen(identificador, cuenta, "icono")


# Para Socios: plan que se asigna en el alta o la renovación
def plan_asignable(identificador) -> Plan:
    """Plan activo y vigente; si no, error de datos bajo el campo plan."""
    codigo = extraer_codigo(identificador)
    plan = _vigentes().filter(codigo=codigo, activo=True).first() if codigo else None
    if plan is None:
        hay_activos = _vigentes().filter(activo=True).exists()
        mensaje = "El plan no existe o está inactivo." if hay_activos else MENSAJE_SIN_PLANES
        raise ValidationError({"plan": [mensaje]})
    return plan
