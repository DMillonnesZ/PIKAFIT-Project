"""
Resumen de la pantalla de Inicio del administrador del gimnasio.

Son datos del gimnasio (socios, membresías, máquinas, bitácora), así que solo lo recibe ese rol; el personal de
clínica no llama a este endpoint. No tiene colección propia: lee de los demás módulos. Cada bloque viene en null
mientras su módulo no exista y el front muestra esa tarjeta vacía; al terminar cada HU se llena aquí su bloque.
"""
from typing import Any

from bitacora.models import RegistroBitacora, TipoEvento
from cuenta.models import Administrador
from cuenta.roles import Rol
from parametros.catalogo import CATALOGO_POR_CLAVE

LIMITE_ACTIVIDAD = 5

# Bloques que aún no tienen módulo (null). Al terminar la HU indicada, el bloque se arma con sus datos.
BLOQUES_PENDIENTES = (
    "socios",  # HU-057, HU-003
    "membresias_activas",  # HU-057
    "maquinas",  # HU-015
    "evolucion_membresias",  # HU-057: nuevas y vencidas por día (gráfica de líneas)
    "estadisticas",  # HU-010, HU-015, HU-057: sedes, clínicas, máquinas en mantenimiento y planes
    "estado_membresias",  # HU-057: activas, por vencer y vencidas (gráfica de dona)
    "proximos_vencimientos",  # HU-057
    "comunicados",  # comunicados
)


def _nombre_rol(valor: str) -> str:
    return Rol(valor).label if valor in Rol.values else valor


# Eventos del personal: el texto lleva el nombre de la cuenta afectada (en la bitácora se guarda su código)
TEXTOS_PERSONAL = {
    TipoEvento.ALTA_PERSONAL: lambda nombre, r: f"Registró a {nombre} como {_nombre_rol(r.valor_nuevo)}",
    TipoEvento.CAMBIO_ROL: lambda nombre, r: (
        f"Cambió el rol de {nombre} de {_nombre_rol(r.valor_anterior)} a {_nombre_rol(r.valor_nuevo)}"
    ),
    TipoEvento.CAMBIO_DATOS_PERSONAL: lambda nombre, r: f"Actualizó los datos de {nombre}",
    TipoEvento.DESACTIVACION_CUENTA: lambda nombre, r: f"Desactivó la cuenta de {nombre}",
    TipoEvento.REACTIVACION_CUENTA: lambda nombre, r: f"Reactivó la cuenta de {nombre}",
    TipoEvento.ELIMINACION_CUENTA: lambda nombre, r: f"Eliminó la cuenta de {nombre}",
    TipoEvento.REENVIO_ACTIVACION: lambda nombre, r: f"Reenvió el código de activación a {nombre}",
    TipoEvento.ACTIVACION_CUENTA: lambda nombre, r: "Activó su cuenta",
}


def describir(registro: RegistroBitacora, nombres: dict[str, str] | None = None) -> str:
    """
    Texto corto de lo que se hizo, para la tabla de actividad reciente.
    nombres: código de cuenta -> nombre actual, para los eventos del personal.
    """
    if registro.tipo in TEXTOS_PERSONAL:
        nombre = (nombres or {}).get(registro.afectado, "una cuenta")
        return TEXTOS_PERSONAL[TipoEvento(registro.tipo)](nombre, registro)
    if registro.tipo == TipoEvento.CAMBIO_PARAMETRO:
        definicion = CATALOGO_POR_CLAVE.get(registro.afectado)
        # Si el parámetro se quitó del catálogo, se muestra su clave tal cual
        nombre = definicion.nombre if definicion else registro.afectado
        unidad = f" {definicion.unidad}" if definicion else ""
        if registro.valor_anterior:
            return f"Cambió «{nombre}» de {registro.valor_anterior} a {registro.valor_nuevo}{unidad}"
        return f"Cambió «{nombre}» a {registro.valor_nuevo}{unidad}"
    return registro.get_tipo_display()


def actividad_reciente() -> list[dict[str, Any]]:
    """Últimos eventos de la bitácora, del más nuevo al más antiguo."""
    registros = list(RegistroBitacora.objects.order_by("-fecha")[:LIMITE_ACTIVIDAD])
    codigos = {registro.afectado for registro in registros if registro.tipo in TEXTOS_PERSONAL}
    nombres = {
        cuenta.codigo: cuenta.nombre_completo for cuenta in Administrador.objects.filter(codigo__in=codigos)
    } if codigos else {}
    return [
        {"fecha": registro.fecha, "responsable": registro.realizado_por_nombre, "accion": describir(registro, nombres)}
        for registro in registros
    ]


def resumen() -> dict[str, Any]:
    """Todos los bloques de Inicio del gimnasio."""
    return {"actividad_reciente": actividad_reciente(), **dict.fromkeys(BLOQUES_PENDIENTES)}
