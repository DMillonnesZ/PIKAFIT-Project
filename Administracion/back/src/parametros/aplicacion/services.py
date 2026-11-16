"""
Reglas de los parámetros del sistema (HU-060).

No conoce HTTP: recibe valores simples y lanza excepciones. Las vistas la llaman y los demás módulos leen un
parámetro con obtener_valor(CLAVE_...).
"""
import logging
from typing import Any

from django.utils import timezone
from rest_framework.exceptions import ValidationError

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento

from parametros.dominio.catalogo import CATALOGO, CATALOGO_POR_CLAVE, GRUPOS, MENOR_QUE, DefinicionParametro
from parametros.dominio.excepciones import ParametroNoEncontrado
from parametros.persistencia.models import Parametro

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
        "grupo": definicion.grupo,
        "grupo_nombre": GRUPOS[definicion.grupo],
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


def _guardar(definicion: DefinicionParametro, valor: int, cuenta) -> Parametro:
    """Guarda un valor ya validado y lo registra en la bitácora; si la bitácora falla, deja el valor anterior."""
    clave = definicion.clave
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
    return guardado


def actualizar_parametro(clave: str, valor: int, cuenta) -> dict[str, Any]:
    """Cambia el valor de un parámetro si está dentro de su rango y guarda quién y cuándo lo cambió."""
    definicion = obtener_definicion(clave)
    if not definicion.minimo <= valor <= definicion.maximo:
        raise ValidationError({"valor": [mensaje_rango(definicion)]})
    _validar_orden(clave, valor)
    return _como_dict(definicion, _guardar(definicion, valor, cuenta))


def _entero(valor: Any) -> int | None:
    """Número entero (o texto con un entero); None si es vacío, decimal, booleano u otro tipo."""
    if isinstance(valor, bool):
        return None
    if isinstance(valor, int):
        return valor
    if isinstance(valor, str) and valor.strip().lstrip("-").isdigit():
        return int(valor.strip())
    return None


def actualizar_parametros(valores: dict[str, Any], cuenta) -> list[dict[str, Any]]:
    """
    Guarda varios parámetros a la vez (el botón "Guardar" de una sección). Todo o nada: si un valor no es válido
    no se guarda ninguno y se devuelven los errores por clave. El orden entre pares (RPE) se revisa con los valores
    nuevos juntos, así se pueden mover ambos límites en un solo guardado. Devuelve la lista completa actualizada.
    """
    errores: dict[str, list[str]] = {}
    nuevos: dict[str, int] = {}
    for clave, crudo in valores.items():
        definicion = CATALOGO_POR_CLAVE.get(clave)
        if definicion is None:
            errores[clave] = ["El parámetro indicado no existe."]
            continue
        valor = _entero(crudo)
        if valor is None or not definicion.minimo <= valor <= definicion.maximo:
            errores[clave] = [mensaje_rango(definicion)]
            continue
        nuevos[clave] = valor

    # Pares con orden: se comparan los valores como quedarían después de guardar
    for menor, mayor in MENOR_QUE:
        if (menor in nuevos or mayor in nuevos) and menor not in errores and mayor not in errores:
            valor_menor = nuevos.get(menor, obtener_valor(menor))
            valor_mayor = nuevos.get(mayor, obtener_valor(mayor))
            if valor_menor >= valor_mayor:
                if menor in nuevos:
                    errores[menor] = [f"Debe ser menor que «{CATALOGO_POR_CLAVE[mayor].nombre}» ({valor_mayor})."]
                if mayor in nuevos:
                    errores[mayor] = [f"Debe ser mayor que «{CATALOGO_POR_CLAVE[menor].nombre}» ({valor_menor})."]

    if errores:
        raise ValidationError(errores)

    for clave, valor in nuevos.items():
        if valor != obtener_valor(clave):  # sin cambio real no se guarda ni se registra en la bitácora
            _guardar(CATALOGO_POR_CLAVE[clave], valor, cuenta)
    return listar_parametros()
