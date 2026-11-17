"""
Asistencias a la sede: el lector lee el pase QR del socio en el panel y aquí se registra.

- El pase lo genera el back del socio (dura 60 segundos y sirve una vez). Solo se consume si el socio puede entrar.
- Puede entrar con la cuenta activa y la membresía en curso (vigente o por vencer). Si no, no se registra nada y
  el lector muestra el motivo con el nombre del socio.
- Una asistencia por socio, sede y día; la segunda lectura del día solo avisa que ya estaba registrada.
- El socio de otra sede también entra: se registra en la sede del lector y se indica de qué sede es.
- Alcance: un administrador de sede registra y ve solo su sede; la administración general elige la sede del lector.
"""
import math
from datetime import date

from django.db import IntegrityError
from django.utils import timezone
from rest_framework.exceptions import ValidationError

from core.excepciones import SinPermiso
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from sedes.aplicacion import services as sedes
from sedes.persistencia.models import Sede
from socios.aplicacion import services as socios
from socios.dominio import estados, fechas
from socios.persistencia.models import Socio

from asistencias.dominio.constantes import POR_PAGINA, PREFIJO_PASE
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
        raise ValidationError({"sede": ["Elige la sede del lector."]})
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
    """{"estado": "registrada" | "ya_registrada", "asistencia", "socio", "otra_sede"}."""
    sede = _sede_del_lector(cuenta, identificador_sede)
    token = _token(texto_qr)
    socio_id = pases.vigente(token)
    socio = Socio.objects.filter(pk=socio_id).first() if socio_id else None
    if socio is None:
        raise PaseVencido()
    hoy = fechas.hoy()
    estado = estados.de(socio, hoy, socios.dias_aviso())
    if estado not in PUEDE_ENTRAR:
        raise AccesoNoPermitido(_motivo(socio, estado))
    if not pases.usar(token, sede.pk):
        raise PaseVencido()

    ahora = timezone.now()
    existente = Asistencia.objects.filter(socio_id=socio.pk, sede_id=sede.pk, dia=hoy).first()
    resultado = "ya_registrada"
    if existente is None:
        try:
            existente = Asistencia.objects.create(socio_id=socio.pk, sede_id=sede.pk, dia=hoy, fecha=ahora,
                                                  registrada_por=cuenta.codigo,
                                                  registrada_por_nombre=cuenta.nombre_completo)
            resultado = "registrada"
            Socio.objects.filter(pk=socio.pk).update(ultima_asistencia=ahora)
        except IntegrityError:  # otro lector la registró en el mismo instante
            existente = Asistencia.objects.get(socio_id=socio.pk, sede_id=sede.pk, dia=hoy)
    return {"estado": resultado, "asistencia": existente, "socio": socio, "sede": sede,
            "otra_sede": socio.sede_id != sede.pk}


def del_dia(cuenta, filtros: dict) -> dict:
    """Asistencias de un día (hoy por defecto) de la sede (o de todas, para la general), la más reciente primero."""
    dia: date = filtros.get("fecha") or fechas.hoy()
    consulta = Asistencia.objects.filter(dia=dia)
    sede_id = socios.sede_de_consulta(cuenta, filtros.get("sede"))
    if sede_id is not None:
        consulta = consulta.filter(sede_id=sede_id)
    return {"fecha": dia, **_pagina(consulta, filtros)}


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
