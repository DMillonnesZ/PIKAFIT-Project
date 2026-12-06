"""
Historial de un registro desde su "Ver historial" (clínica, plan o comunicado). Además de los cambios hechos en el
panel (la bitácora), muestra lo que ese registro vivió aunque se haya cargado con los datos iniciales: cuándo se
registró, las atenciones de la clínica, las membresías vendidas con el plan y la publicación del comunicado.
"""
from dataclasses import dataclass
from datetime import datetime, timezone as dt_timezone

from django.utils import timezone

from bitacora.persistencia.models import TipoEvento
from clinicas.persistencia import atenciones
from clinicas.persistencia.models import Clinica
from comunicados.persistencia.models import Comunicado
from cuenta.persistencia.models import Administrador
from planes.persistencia.models import Plan
from socios.persistencia.models import Membresia, Socio, TipoMembresia

from reportes.dominio.actividad import Modulo

MAXIMO = 1000  # hechos por registro: los más recientes


@dataclass(frozen=True)
class Hecho:
    """Algo que pasó con el registro y no está en la bitácora."""

    fecha: datetime
    responsable: str  # código de la cuenta que lo hizo ("" si se cargó con los datos iniciales)
    responsable_nombre: str
    accion: str
    modulo: str  # etiqueta del módulo, como en la tabla


def _utc(valor: datetime) -> datetime:
    """Las atenciones las escribe el back del socio en UTC sin zona."""
    return valor.replace(tzinfo=dt_timezone.utc) if timezone.is_naive(valor) else valor


def _socios(ids) -> dict:
    return {socio.pk: socio for socio in Socio.objects.filter(pk__in=list(ids))}


def _de_quien(socio) -> str:
    return f"{socio.nombre_completo} (DNI {socio.dni})" if socio else "un socio eliminado"


def _de_clinica(clinica: Clinica, tipos: set[str]) -> list[Hecho]:
    hechos = []
    if TipoEvento.ALTA_CLINICA not in tipos:
        hechos.append(Hecho(clinica.fecha_creacion, "", "Datos iniciales", f"Se afilió la clínica {clinica.nombre}",
                            Modulo.CLINICAS.label))
    filas, _ = atenciones.atendidas(clinica.pk, None, None, limite=MAXIMO)
    socios = _socios({fila["socio_id"] for fila in filas})
    for fila in filas:
        qr = fila.get("qr") or {}
        hechos.append(Hecho(_utc(fila["atendida_en"]), qr.get("generado_por", ""), qr.get("generado_por_nombre", "—"),
                            f"Atendió a {_de_quien(socios.get(fila['socio_id']))}", Modulo.CLINICAS.label))
    return hechos


def _de_plan(plan: Plan, tipos: set[str]) -> list[Hecho]:
    hechos = []
    if TipoEvento.ALTA_PLAN not in tipos:
        hechos.append(Hecho(plan.fecha_creacion, "", "Datos iniciales", f"Se creó el plan {plan.nombre}",
                            Modulo.PLANES.label))
    ventas = list(Membresia.objects.filter(plan_id=plan.pk).order_by("-fecha_registro")[:MAXIMO])
    socios = _socios({venta.socio_id for venta in ventas})
    for venta in ventas:
        verbo = "Renovó" if venta.tipo == TipoMembresia.RENOVACION else "Vendió"
        hechos.append(Hecho(venta.fecha_registro, venta.registrada_por, venta.registrada_por_nombre or "—",
                            f"{verbo} el plan a {_de_quien(socios.get(venta.socio_id))} por S/ {venta.precio}",
                            Modulo.SOCIOS.label))
    return hechos


def _de_comunicado(comunicado: Comunicado, tipos: set[str]) -> list[Hecho]:
    autor = Administrador.objects.filter(pk=comunicado.autor_id).first()
    codigo, nombre = (autor.codigo, autor.nombre_completo) if autor else ("", "—")
    titulo = f"«{comunicado.titulo}»"
    hechos = []
    if TipoEvento.ALTA_COMUNICADO not in tipos:
        hechos.append(Hecho(comunicado.fecha_creacion, codigo, nombre, f"Redactó el comunicado {titulo}",
                            Modulo.COMUNICADOS.label))
    publicado = comunicado.fecha_publicacion
    if (TipoEvento.PUBLICACION_COMUNICADO not in tipos and not comunicado.borrador and publicado
            and publicado <= timezone.now()):
        hechos.append(Hecho(publicado, codigo, nombre, f"Se publicó el comunicado {titulo}",
                            Modulo.COMUNICADOS.label))
    if TipoEvento.ARCHIVO_COMUNICADO not in tipos and comunicado.archivado and comunicado.fecha_archivo:
        hechos.append(Hecho(comunicado.fecha_archivo, codigo, nombre, f"Se archivó el comunicado {titulo}",
                            Modulo.COMUNICADOS.label))
    return hechos


def hechos(codigo: str, tipos_en_bitacora: set[str]) -> list[Hecho]:
    """
    Lo que pasó con el registro fuera de la bitácora. tipos_en_bitacora: los eventos que ya tiene (si su alta está en la
    bitácora no se repite).
    """
    if not codigo:
        return []
    for modelo, armar in ((Clinica, _de_clinica), (Plan, _de_plan), (Comunicado, _de_comunicado)):
        objeto = modelo.objects.filter(codigo=codigo).first()
        if objeto is not None:
            return armar(objeto, tipos_en_bitacora)
    return []


def filtrar(lista: list[Hecho], modulo: str = "", accion: str = "", responsable: str = "") -> list[Hecho]:
    """Los mismos filtros de la pestaña: una acción concreta de la bitácora deja fuera estos hechos."""
    if accion:
        return []
    if modulo:
        lista = [hecho for hecho in lista if hecho.modulo == Modulo(modulo).label]
    if responsable:
        lista = [hecho for hecho in lista if hecho.responsable == responsable]
    return lista
