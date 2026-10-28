"""
Reglas de los parámetros del sistema (HU-060).

No conoce HTTP: recibe valores simples y lanza excepciones. Las vistas la llaman y los demás módulos leen un
parámetro con obtener_valor(CLAVE_...).
"""
import logging
from typing import Any

from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora import services as bitacora
from bitacora.models import TipoEvento

from .catalogo import CATALOGO, CATALOGO_POR_CLAVE, MENOR_QUE, DefinicionParametro
from .excepciones import ParametroNoEncontrado
from .models import Parametro

# Cada cambio queda en la bitácora (colección bitacora) y también en el log
registro = logging.getLogger("parametros")


def obtener_definicion(clave: str) -> DefinicionParametro:
    """Definición del catálogo para la clave; si no existe, 404."""
    definicion = CATALOGO_POR_CLAVE.get(clave)
    if definicion is None:
        raise ParametroNoEncontrado()
    return definicion


def mensaje_rango(definicion: DefinicionParametro) -> str:
    """Texto con el rango permitido: se usa en todo rechazo del valor (CA-060.2)."""
    return f"Ingresa un número entero entre {definicion.minimo} y {definicion.maximo} {definicion.unidad}."


def _validar_orden(clave: str, valor: int) -> None:
    """Pares que deben mantener su orden: el RPE de sobrecarga siempre menor que el de descarga."""
    for menor, mayor in MENOR_QUE:
        if clave == menor:
            tope = obtener_valor(mayor)
            if valor >= tope:
                raise ValidationError({"valor": [f"Debe ser menor que «{CATALOGO_POR_CLAVE[mayor].nombre}» ({tope})."]})
        elif clave == mayor:
            piso = obtener_valor(menor)
            if valor <= piso:
                raise ValidationError({"valor": [f"Debe ser mayor que «{CATALOGO_POR_CLAVE[menor].nombre}» ({piso})."]})


def _como_dict(definicion: DefinicionParametro, guardado: Parametro | None) -> dict[str, Any]:
    """Une el catálogo (texto y rango) con el valor guardado; sin valor guardado rige el de por defecto."""
    return {
        "clave": definicion.clave,
        "nombre": definicion.nombre,
        "descripcion": definicion.descripcion,
        "unidad": definicion.unidad,
        "minimo": definicion.minimo,
        "maximo": definicion.maximo,
        "por_defecto": definicion.por_defecto,
        "valor": guardado.valor if guardado is not None else definicion.por_defecto,
        "fecha_actualizacion": guardado.fecha_actualizacion if guardado is not None else None,
        "actualizado_por": guardado.actualizado_por if guardado is not None else None,
    }


def listar_parametros() -> list[dict[str, Any]]:
    """Todos los parámetros del catálogo, en su orden, con el valor vigente de cada uno."""
    guardados = {parametro.clave: parametro for parametro in Parametro.objects.all()}
    return [_como_dict(definicion, guardados.get(definicion.clave)) for definicion in CATALOGO]


def obtener_valor(clave: str) -> int:
    """Valor vigente de un parámetro: el que cambió el administrador o, si no lo cambió, el de por defecto."""
    definicion = obtener_definicion(clave)
    guardado = Parametro.objects.filter(clave=clave).first()
    return guardado.valor if guardado is not None else definicion.por_defecto


def actualizar_parametro(clave: str, valor: int, cuenta) -> dict[str, Any]:
    """Cambia el valor de un parámetro si está dentro de su rango y guarda quién y cuándo lo cambió."""
    definicion = obtener_definicion(clave)
    if not definicion.minimo <= valor <= definicion.maximo:
        raise ValidationError({"valor": [mensaje_rango(definicion)]})
    _validar_orden(clave, valor)

    previo = Parametro.objects.filter(clave=clave).first()
    anterior = previo.valor if previo is not None else definicion.por_defecto
    guardado, _ = Parametro.objects.update_or_create(
        clave=clave,
        defaults={"valor": valor, "fecha_actualizacion": timezone.now(), "actualizado_por": cuenta.codigo},
    )
    try:
        bitacora.registrar(TipoEvento.CAMBIO_PARAMETRO, cuenta, clave, anterior, valor)
    except Exception:
        # MongoDB sin réplica no tiene transacciones: si la bitácora falla se devuelve el valor anterior,
        # para que nunca quede un cambio sin registrar (RNF-10)
        if previo is None:
            guardado.delete()
        else:
            previo.save()
        registro.exception("No se pudo registrar en la bitácora el cambio de %s; se devolvió el valor anterior", clave)
        raise
    registro.info("Parámetro %s: %s -> %s (cuenta %s)", clave, anterior, valor, cuenta.codigo)
    return _como_dict(definicion, guardado)
