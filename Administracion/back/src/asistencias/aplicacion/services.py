"""
Asistencias a la sede: el escáner lee el pase QR del socio en el panel (o se ingresa su DNI) y aquí se registra.

- El pase lo genera el back del socio (dura 60 segundos y sirve una vez). Solo se consume si se registra algo.
- Para el ingreso: cuenta activa y membresía en curso (vigente o por vencer). Si no, no se registra nada y el escáner
  muestra el motivo con el nombre del socio. La salida siempre se registra.
- Una asistencia por socio, sede y día: la primera lectura es el ingreso; la siguiente, pasados unos minutos, la
  salida. Antes de ese tiempo o con la salida ya registrada, solo avisa.
- Por DNI (manual) siguen las mismas reglas; queda anotado el método para la auditoría.
- El socio de otra sede también entra: se registra en la sede del escáner y se indica de qué sede es.
- Alcance: un jefe de sede registra y ve solo su sede; la gerencia general elige la sede del escáner.
"""
import math
from datetime import date, timedelta

from django.db import IntegrityError
from django.db.models import Q
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from core.excepciones import RecursoNoEncontrado, SinPermiso
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from sedes.aplicacion import services as sedes
from sedes.persistencia.models import Sede
from socios.aplicacion import services as socios
from socios.dominio import estados, fechas
from socios.persistencia.models import Socio
from reportes.dominio.rango import Rango, resolver  # el mismo rango que usan los reportes

from asistencias.dominio.constantes import (
    AYER,
    HOY,
    MINUTOS_MINIMOS_SALIDA,
    POR_PAGINA,
    PREFIJO_PASE,
    Metodo,
    Tipo,
)
from asistencias.dominio.excepciones import AccesoNoPermitido, PaseInvalido, PaseVencido
from asistencias.persistencia import pases
from asistencias.persistencia.models import Asistencia

PUEDE_ENTRAR = {estados.Estado.VIGENTE, estados.Estado.POR_VENCER}


def _sede_del_lector(cuenta, identificador_sede) -> Sede:
    """De sede: la suya (activa). General: la que eligió en la pantalla del lector."""
    if not es_general(cuenta):
        sede = Sede.objects.filter(pk=cuenta.sede_id, eliminada=False, activa=True).first()
        if sede is None:
            raise SinPermiso("Tu sede está inactiva: no se pueden registrar asistencias en ella.")
        if identificador_sede and extraer_codigo(identificador_sede) != sede.codigo:
            raise SinPermiso("Solo puedes registrar asistencias en tu sede.")
        return sede
    if not identificador_sede:
        raise ValidationError({"sede": ["Elige la sede del escáner."]})
    return sedes.sede_asignable(identificador_sede)


def _token(texto_qr: str) -> str:
    texto = (texto_qr or "").strip()
    if not texto.startswith(PREFIJO_PASE) or len(texto) <= len(PREFIJO_PASE):
        raise PaseInvalido()
    return texto[len(PREFIJO_PASE):]


def _motivo(socio: Socio, estado) -> str:
    nombre = socio.nombre_completo
    if estado == estados.Estado.INACTIVO:
        return f"La cuenta de {nombre} está desactivada. Revisa su estado en Socios."
    if estado == estados.Estado.POR_INICIAR:
        return f"La membresía de {nombre} empieza el {fechas.texto(socio.fecha_inicio)}."
    return f"La membresía de {nombre} venció el {fechas.texto(socio.fecha_fin)}. Puede renovarla en recepción."


def registrar(texto_qr: str, identificador_sede, cuenta) -> dict:
    """Lectura del pase QR. {"estado": "registrada" | "salida_registrada" | "ya_registrada", ...}."""
    sede = _sede_del_lector(cuenta, identificador_sede)
    token = _token(texto_qr)
    socio_id = pases.vigente(token)
    socio = Socio.objects.filter(pk=socio_id).first() if socio_id else None
    if socio is None:
        raise PaseVencido()

    def consumir():
        if not pases.usar(token, sede.pk):  # otro escáner lo usó un instante antes
            raise PaseVencido()

    return _marcar(socio, sede, cuenta, Metodo.QR, consumir)


def registrar_manual(dni: str, identificador_sede, cuenta) -> dict:
    """Ingreso o salida por DNI, cuando el socio no puede mostrar su pase. Mismas reglas que con el QR."""
    sede = _sede_del_lector(cuenta, identificador_sede)
    socio = Socio.objects.filter(dni=dni).first()
    if socio is None:
        raise RecursoNoEncontrado("No hay un socio con ese DNI.")
    return _marcar(socio, sede, cuenta, Metodo.MANUAL, lambda: None)


def _marcar(socio: Socio, sede: Sede, cuenta, metodo: str, consumir) -> dict:
    hoy, ahora = fechas.hoy(), timezone.now()
    existente = Asistencia.objects.filter(socio_id=socio.pk, sede_id=sede.pk, dia=hoy).first()
    if existente is not None:
        return _salida_o_aviso(existente, socio, sede, cuenta, metodo, consumir, ahora)

    estado = estados.de(socio, hoy, socios.dias_aviso())
    if estado not in PUEDE_ENTRAR:
        raise AccesoNoPermitido(_motivo(socio, estado))
    consumir()
    resultado = "ya_registrada"
    try:
        existente = Asistencia.objects.create(socio_id=socio.pk, sede_id=sede.pk, dia=hoy, fecha=ahora,
                                              plan_id=socio.plan_id, plan_nombre=socio.plan_nombre,
                                              registrada_por=cuenta.codigo,
                                              registrada_por_nombre=cuenta.nombre_completo, metodo=metodo)
        resultado = "registrada"
        Socio.objects.filter(pk=socio.pk).update(ultima_asistencia=ahora)
    except IntegrityError:  # otro escáner la registró en el mismo instante
        existente = Asistencia.objects.get(socio_id=socio.pk, sede_id=sede.pk, dia=hoy)
    return _resultado(resultado, existente, socio, sede)


def _salida_o_aviso(asistencia: Asistencia, socio, sede, cuenta, metodo, consumir, ahora) -> dict:
    """Con el ingreso de hoy ya registrado: la salida si pasaron unos minutos; si no (o ya salió), solo avisa."""
    if asistencia.salida is not None or ahora - asistencia.fecha < timedelta(minutes=MINUTOS_MINIMOS_SALIDA):
        return _resultado("ya_registrada", asistencia, socio, sede)
    consumir()
    actualizadas = Asistencia.objects.filter(pk=asistencia.pk, salida=None).update(
        salida=ahora, salida_por_nombre=cuenta.nombre_completo, salida_metodo=metodo)
    asistencia.refresh_from_db()
    return _resultado("salida_registrada" if actualizadas else "ya_registrada", asistencia, socio, sede)


def _resultado(estado: str, asistencia: Asistencia, socio: Socio, sede: Sede) -> dict:
    return {"estado": estado, "asistencia": asistencia, "socio": socio, "sede": sede,
            "otra_sede": socio.sede_id != sede.pk}


def del_dia(cuenta, filtros: dict) -> dict:
    """Asistencias de un día (hoy por defecto) de la sede (o de todas, para la general), la más reciente primero."""
    dia: date = filtros.get("fecha") or fechas.hoy()
    consulta = Asistencia.objects.filter(dia=dia)
    sede_id = socios.sede_de_consulta(cuenta, filtros.get("sede"))
    if sede_id is not None:
        consulta = consulta.filter(sede_id=sede_id)
    return {"fecha": dia, **_pagina(consulta, filtros)}


def rango_historial(clave: str, desde: date | None, hasta: date | None):
    """Hoy, ayer o los rangos de los reportes (7, 30 días, este mes… o personalizado)."""
    hoy = fechas.hoy()
    if clave == HOY:
        return Rango(hoy, hoy)
    if clave == AYER:
        return Rango(hoy - timedelta(days=1), hoy - timedelta(days=1))
    return resolver(clave, desde, hasta)


def movimientos(cuenta, filtros: dict) -> dict:
    """
    Ingresos y salidas del rango (de la sede o, para la general, de todas o las elegidas), del más reciente al más
    antiguo. Filtros: tipo (ingreso o salida) y búsqueda por nombre o DNI del socio.
    """
    rango = rango_historial(filtros.get("rango") or HOY, filtros.get("desde"), filtros.get("hasta"))
    consulta = Asistencia.objects.filter(dia__gte=rango.desde, dia__lte=rango.hasta)
    sedes_ids = socios.sedes_de_consulta(cuenta, filtros.get("sede", []))
    if sedes_ids is not None:
        consulta = consulta.filter(sede_id__in=sedes_ids)
    palabras = filtros.get("busqueda", "").split()
    if palabras:
        encontrados = Socio.objects.all()
        for palabra in palabras:
            encontrados = encontrados.filter(
                Q(nombres__icontains=palabra) | Q(apellidos__icontains=palabra) | Q(dni__icontains=palabra))
        consulta = consulta.filter(socio_id__in=list(encontrados.values_list("pk", flat=True)))
    tipo = filtros.get("tipo", "")
    if tipo == Tipo.SALIDA:
        consulta = consulta.filter(salida__isnull=False)

    eventos = []
    for asistencia in consulta:
        if tipo != Tipo.SALIDA:
            eventos.append((asistencia.fecha, Tipo.INGRESO, asistencia))
        if asistencia.salida is not None and tipo != Tipo.INGRESO:
            eventos.append((asistencia.salida, Tipo.SALIDA, asistencia))
    eventos.sort(key=lambda evento: evento[0], reverse=True)

    total = len(eventos)
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    paginas = max(1, math.ceil(total / por_pagina))
    pagina = min(filtros.get("pagina", 1), paginas)
    inicio = (pagina - 1) * por_pagina
    visibles = eventos[inicio: inicio + por_pagina]
    return {
        "resultados": [{"tipo": tipo_evento, "fecha": momento, "asistencia": asistencia}
                       for momento, tipo_evento, asistencia in visibles],
        "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
        "desde": inicio + 1 if total else 0, "hasta": inicio + len(visibles),
        "ingresos": sum(1 for _, t, _ in eventos if t == Tipo.INGRESO),
        "salidas": sum(1 for _, t, _ in eventos if t == Tipo.SALIDA),
        "rango": rango,
    }


def de_socio(identificador, cuenta, filtros: dict) -> dict:
    """Historial de asistencias de un socio (de su alcance), en cualquier sede."""
    socio = socios.obtener(identificador, cuenta)
    return {"socio": socio, **_pagina(Asistencia.objects.filter(socio_id=socio.pk), filtros)}


def _pagina(consulta, filtros: dict) -> dict:
    total = consulta.count()
    por_pagina = filtros.get("por_pagina") or POR_PAGINA
    paginas = max(1, math.ceil(total / por_pagina))
    pagina = min(filtros.get("pagina", 1), paginas)
    inicio = (pagina - 1) * por_pagina
    resultados = list(consulta.order_by("-fecha")[inicio: inicio + por_pagina])
    return {"resultados": resultados, "total": total, "pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
            "desde": inicio + 1 if total else 0, "hasta": inicio + len(resultados)}


def contexto(asistencias) -> dict:
    """Socios y sedes de las filas (una consulta por tipo) para el serializer."""
    asistencias = list(asistencias)
    socios_ids = {a.socio_id for a in asistencias}
    sedes_ids = {a.sede_id for a in asistencias}
    return {
        "socios": {s.pk: s for s in Socio.objects.filter(pk__in=socios_ids)} if socios_ids else {},
        "sedes": {s.pk: s for s in Sede.objects.filter(pk__in=sedes_ids)} if sedes_ids else {},
    }
