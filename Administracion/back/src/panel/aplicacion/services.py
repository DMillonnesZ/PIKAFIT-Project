"""
Resumen de la pantalla de Inicio del personal del gimnasio.

Son datos del gimnasio (socios, membresías, máquinas, bitácora), así que solo lo recibe ese rol; el personal de
clínica no llama a este endpoint. No tiene colección propia: lee de los demás módulos. Cada bloque viene en null
mientras su módulo no exista y el front muestra esa tarjeta vacía; al terminar cada HU se llena aquí su bloque.
Los números de socios y membresías los calcula socios.estadisticas.
"""
from typing import Any

from bitacora.persistencia.models import RegistroBitacora, TipoEvento
from cuenta.persistencia.models import Administrador
from cuenta.dominio.roles import Rol
from clinicas.persistencia.models import Clinica
from sedes.persistencia.models import Sede
from parametros.dominio.catalogo import CATALOGO_POR_CLAVE, RETIRADOS
from planes.aplicacion import services as planes
from planes.persistencia.models import Plan
from socios.aplicacion import estadisticas as estadisticas_socios
from socios.persistencia.models import Socio
from maquinas.aplicacion import services as maquinas
from maquinas.persistencia.models import Maquina
from rutinas.persistencia.models import Rutina
from comunicados.aplicacion import services as comunicados
from comunicados.dominio import textos as textos_comunicados

LIMITE_ACTIVIDAD = 5


def _campos(registro) -> str:
    """Qué campos cambió una edición ("Cambió: precio, nombre" -> " (precio, nombre)"); vacío si no se anotaron."""
    texto = registro.valor_nuevo or ""
    return f" ({texto.removeprefix('Cambió:').strip()})" if texto.startswith("Cambió:") else ""


def _nombre_rol(valor: str) -> str:
    """Los registros nuevos guardan el nombre del cargo; los anteriores, el valor del rol."""
    return Rol(valor).label if valor in Rol.values else valor


# Eventos del personal: el texto lleva el nombre de la cuenta afectada (en la bitácora se guarda su código)
TEXTOS_PERSONAL = {
    TipoEvento.ALTA_PERSONAL: lambda nombre, r: f"Registró a {nombre} como {_nombre_rol(r.valor_nuevo)}",
    TipoEvento.CAMBIO_ROL: lambda nombre, r: (
        f"Cambió el cargo de {nombre} de {_nombre_rol(r.valor_anterior)} a {_nombre_rol(r.valor_nuevo)}"
    ),
    TipoEvento.CAMBIO_DATOS_PERSONAL: lambda nombre, r: f"Actualizó los datos de {nombre}",
    TipoEvento.DESACTIVACION_CUENTA: lambda nombre, r: f"Desactivó la cuenta de {nombre}",
    TipoEvento.REACTIVACION_CUENTA: lambda nombre, r: f"Reactivó la cuenta de {nombre}",
    TipoEvento.ELIMINACION_CUENTA: lambda nombre, r: f"Eliminó la cuenta de {nombre}",
    TipoEvento.ASIGNACION_SEDE: lambda nombre, r: f"Asignó a {nombre} a {r.valor_nuevo}",
    TipoEvento.ASIGNACION_CLINICA: lambda nombre, r: f"Asignó a {nombre} a la clínica {r.valor_nuevo}",
    TipoEvento.REENVIO_ACTIVACION: lambda nombre, r: f"Reenvió el código de activación a {nombre}",
    TipoEvento.ACTIVACION_CUENTA: lambda nombre, r: "Activó su cuenta",
}

# Eventos de sedes: el texto lleva el nombre actual de la sede (en la bitácora se guarda su código)
TEXTOS_SEDE = {
    TipoEvento.ALTA_SEDE: lambda nombre, r: f"Registró la sede {nombre}",
    TipoEvento.CAMBIO_DATOS_SEDE: lambda nombre, r: f"Actualizó la sede {nombre}{_campos(r)}",
    TipoEvento.CAMBIO_FOTO_SEDE: lambda nombre, r: f"Cambió la foto de la sede {nombre}",
    TipoEvento.DESACTIVACION_SEDE: lambda nombre, r: f"Desactivó la sede {nombre}",
    TipoEvento.REACTIVACION_SEDE: lambda nombre, r: f"Reactivó la sede {nombre}",
    TipoEvento.CAMBIO_SEDE_PRINCIPAL: lambda nombre, r: f"Cambió la sede principal a {nombre}",
    TipoEvento.ELIMINACION_SEDE: lambda nombre, r: f"Eliminó la sede {nombre}",
}

# Eventos de clínicas: el texto lleva el nombre actual de la clínica (en la bitácora se guarda su código)
TEXTOS_CLINICA = {
    TipoEvento.ALTA_CLINICA: lambda nombre, r: f"Registró la clínica {nombre}",
    TipoEvento.CAMBIO_DATOS_CLINICA: lambda nombre, r: f"Actualizó la clínica {nombre}{_campos(r)}",
    TipoEvento.CAMBIO_FOTO_CLINICA: lambda nombre, r: (
        f"{'Quitó' if r.valor_nuevo == 'sin foto' else 'Cambió'} la foto de la clínica {nombre}"
    ),
    TipoEvento.DESACTIVACION_CLINICA: lambda nombre, r: f"Desactivó la clínica {nombre}",
    TipoEvento.REACTIVACION_CLINICA: lambda nombre, r: f"Reactivó la clínica {nombre}",
    TipoEvento.ELIMINACION_CLINICA: lambda nombre, r: f"Eliminó la clínica {nombre}",
}

# Eventos de planes y socios (HU-057): el texto lleva el nombre actual del plan o del socio
TEXTOS_PLAN = {
    TipoEvento.ALTA_PLAN: lambda nombre, r: f"Creó el plan {nombre}",
    TipoEvento.CAMBIO_DATOS_PLAN: lambda nombre, r: f"Actualizó el plan {nombre}{_campos(r)}",
    TipoEvento.DESACTIVACION_PLAN: lambda nombre, r: f"Desactivó el plan {nombre}",
    TipoEvento.REACTIVACION_PLAN: lambda nombre, r: f"Reactivó el plan {nombre}",
    TipoEvento.ELIMINACION_PLAN: lambda nombre, r: f"Eliminó el plan {nombre}",
    TipoEvento.CAMBIO_FOTO_PLAN: lambda nombre, r: (
        f"{planes.TEXTOS_IMAGEN.get(r.valor_nuevo, 'Cambió la tarjeta')} del plan {nombre}"
    ),
}
TEXTOS_MAQUINA = {
    TipoEvento.ALTA_MAQUINA: lambda nombre, r: f"Registró la máquina {nombre}",
    TipoEvento.CAMBIO_DATOS_MAQUINA: lambda nombre, r: f"Actualizó la máquina {nombre}{_campos(r)}",
    TipoEvento.CAMBIO_ESTADO_MAQUINA: lambda nombre, r: f"Cambió el estado de la máquina {nombre} a {r.valor_nuevo}",
    TipoEvento.CAMBIO_FOTO_MAQUINA: lambda nombre, r: f"Cambió la foto de la máquina {nombre}",
    # Una máquina eliminada ya no está en la lista: su nombre queda en valor_anterior
    TipoEvento.ELIMINACION_MAQUINA: lambda nombre, r: f"Eliminó la máquina {r.valor_anterior}",
}

TEXTOS_RUTINA = {
    TipoEvento.ALTA_RUTINA: lambda nombre, r: f"Subió la rutina {nombre}",
    TipoEvento.CAMBIO_RUTINA: lambda nombre, r: f"Actualizó la rutina {nombre}",
    TipoEvento.CAMBIO_MEDIO_RUTINA: lambda nombre, r: f"Cambió el GIF o video de la rutina {nombre}: {r.valor_nuevo}",
    TipoEvento.DESTACADO_RUTINA: lambda nombre, r: (
        f"Destacó la rutina {nombre}" if r.valor_nuevo == "destacada" else f"Quitó de destacadas la rutina {nombre}"
    ),
    TipoEvento.ELIMINACION_RUTINA: lambda nombre, r: f"Eliminó la rutina {nombre}",
}


def _texto_cambio_opcion(registro) -> str:
    """valor_nuevo: "la categoría Cardio: desactivada" → "Desactivó la categoría de máquinas Cardio"."""
    texto, _, accion = registro.valor_nuevo.partition(": ")
    verbo = {"activada": "Activó", "desactivada": "Desactivó"}.get(accion, "Actualizó")
    return f"{verbo} {texto}"


# Catálogo de máquinas: el texto ya viene armado ("la categoría Cardio", "el grupo muscular Pecho")
TEXTOS_OPCION_MAQUINA = {
    TipoEvento.ALTA_OPCION_MAQUINA: lambda r: f"Agregó {r.valor_nuevo} de máquinas",
    TipoEvento.CAMBIO_OPCION_MAQUINA: _texto_cambio_opcion,
    TipoEvento.ELIMINACION_OPCION_MAQUINA: lambda r: f"Eliminó {r.valor_anterior} de máquinas",
}
TEXTOS_SOCIO = {
    TipoEvento.ALTA_SOCIO: lambda nombre, r: f"Registró al socio {nombre}",
    TipoEvento.CAMBIO_DATOS_SOCIO: lambda nombre, r: f"Actualizó los datos del socio {nombre}{_campos(r)}",
    TipoEvento.RENOVACION_MEMBRESIA: lambda nombre, r: f"Renovó la membresía de {nombre}",
    TipoEvento.DESACTIVACION_SOCIO: lambda nombre, r: f"Desactivó la cuenta del socio {nombre}",
    TipoEvento.REACTIVACION_SOCIO: lambda nombre, r: f"Reactivó la cuenta del socio {nombre}",
    TipoEvento.ENVIO_CODIGO_SOCIO: lambda nombre, r: f"Envió un nuevo código de activación a {nombre}",
}


def describir(registro: RegistroBitacora, nombres: dict[str, str] | None = None) -> str:
    """
    Texto corto de lo que se hizo, para la tabla de actividad reciente.
    nombres: código de cuenta, sede o clínica -> nombre actual, para los eventos del personal, sedes y clínicas.
    """
    if registro.tipo in TEXTOS_PERSONAL:
        nombre = (nombres or {}).get(registro.afectado, "una cuenta")
        return TEXTOS_PERSONAL[TipoEvento(registro.tipo)](nombre, registro)
    if registro.tipo in TEXTOS_SEDE:
        nombre = (nombres or {}).get(registro.afectado, "")
        return TEXTOS_SEDE[TipoEvento(registro.tipo)](nombre, registro).replace("  ", " ")
    if registro.tipo in TEXTOS_CLINICA:
        nombre = (nombres or {}).get(registro.afectado, "")
        return TEXTOS_CLINICA[TipoEvento(registro.tipo)](nombre, registro).replace("  ", " ")
    if registro.tipo in TEXTOS_PLAN:
        # Un plan eliminado ya no está en la lista: su nombre queda en valor_anterior
        nombre = (nombres or {}).get(registro.afectado, registro.valor_anterior)
        return TEXTOS_PLAN[TipoEvento(registro.tipo)](nombre, registro).replace("  ", " ")
    if registro.tipo in TEXTOS_MAQUINA:
        nombre = (nombres or {}).get(registro.afectado, "")
        return TEXTOS_MAQUINA[TipoEvento(registro.tipo)](nombre, registro).replace("  ", " ")
    if registro.tipo in TEXTOS_RUTINA:
        nombre = (nombres or {}).get(registro.afectado, "")
        return TEXTOS_RUTINA[TipoEvento(registro.tipo)](nombre, registro).replace("  ", " ")
    if registro.tipo in TEXTOS_SOCIO:
        nombre = (nombres or {}).get(registro.afectado, "")
        return TEXTOS_SOCIO[TipoEvento(registro.tipo)](nombre, registro).replace("  ", " ")
    if registro.tipo == TipoEvento.DESCARGA_REPORTE:
        return f"Descargó el {registro.valor_nuevo}"
    if registro.tipo in textos_comunicados.TIPOS:
        return textos_comunicados.actividad(registro)
    if registro.tipo in TEXTOS_OPCION_MAQUINA:
        return TEXTOS_OPCION_MAQUINA[TipoEvento(registro.tipo)](registro)
    if registro.tipo == TipoEvento.CAMBIO_PARAMETRO:
        definicion = CATALOGO_POR_CLAVE.get(registro.afectado)
        if definicion:
            nombre, unidad = definicion.nombre, f" {definicion.unidad}"
        elif registro.afectado in RETIRADOS:  # parámetro que ya no se configura: conserva su nombre
            nombre, unidad = RETIRADOS[registro.afectado][0], f" {RETIRADOS[registro.afectado][1]}"
        else:  # clave desconocida: se muestra tal cual
            nombre, unidad = registro.afectado, ""
        if registro.valor_anterior:
            return f"Cambió «{nombre}» de {registro.valor_anterior} a {registro.valor_nuevo}{unidad}"
        return f"Cambió «{nombre}» a {registro.valor_nuevo}{unidad}"
    return registro.get_tipo_display()


def nombres_de(registros) -> dict[str, str]:
    """Código de cuenta, sede, clínica, plan, máquina o socio afectado -> nombre actual (para describir)."""
    codigos = {registro.afectado for registro in registros if registro.tipo in TEXTOS_PERSONAL}
    codigos_sedes = {registro.afectado for registro in registros if registro.tipo in TEXTOS_SEDE}
    codigos_clinicas = {registro.afectado for registro in registros if registro.tipo in TEXTOS_CLINICA}
    nombres = {
        cuenta.codigo: cuenta.nombre_completo for cuenta in Administrador.objects.filter(codigo__in=codigos)
    } if codigos else {}
    if codigos_sedes:
        nombres.update({sede.codigo: sede.nombre for sede in Sede.objects.filter(codigo__in=codigos_sedes)})
    if codigos_clinicas:
        nombres.update({c.codigo: c.nombre for c in Clinica.objects.filter(codigo__in=codigos_clinicas)})
    codigos_planes = {registro.afectado for registro in registros if registro.tipo in TEXTOS_PLAN}
    if codigos_planes:
        nombres.update({plan.codigo: plan.nombre for plan in Plan.objects.filter(codigo__in=codigos_planes)})
    codigos_maquinas = {registro.afectado for registro in registros if registro.tipo in TEXTOS_MAQUINA}
    if codigos_maquinas:
        nombres.update({m.codigo: m.nombre for m in Maquina.objects.filter(codigo__in=codigos_maquinas)})
    codigos_rutinas = {registro.afectado for registro in registros if registro.tipo in TEXTOS_RUTINA}
    if codigos_rutinas:
        nombres.update({r.codigo: r.nombre for r in Rutina.objects.filter(codigo__in=codigos_rutinas)})
    codigos_socios = {registro.afectado for registro in registros if registro.tipo in TEXTOS_SOCIO}
    if codigos_socios:
        nombres.update({s.codigo: s.nombre_completo for s in Socio.objects.filter(codigo__in=codigos_socios)})
    return nombres


def actividad_reciente() -> list[dict[str, Any]]:
    """Últimos eventos de la bitácora, del más nuevo al más antiguo."""
    registros = list(RegistroBitacora.objects.order_by("-fecha")[:LIMITE_ACTIVIDAD])
    nombres = nombres_de(registros)
    return [
        {"fecha": registro.fecha, "responsable": registro.realizado_por_nombre, "accion": describir(registro, nombres)}
        for registro in registros
    ]


def estadisticas(en_mantenimiento: int | None = None) -> dict[str, int | None]:
    """
    Conteos de Estadísticas clave. Las sedes, clínicas y planes son de toda la empresa; las máquinas en
    mantenimiento llegan ya contadas según el alcance (todas las sedes o la del administrador).
    """
    return {
        "sedes_activas": Sede.objects.filter(eliminada=False, activa=True).count(),
        "clinicas_afiliadas": Clinica.objects.filter(eliminada=False, activa=True).count(),
        "maquinas_mantenimiento": en_mantenimiento,
        "planes_activos": planes.activos(),
    }


def resumen(general: bool = True, sede_id=None) -> dict[str, Any]:
    """
    Todos los bloques de Inicio del gimnasio. La actividad reciente (bitácora de toda la empresa) solo la ve la
    gerencia general; un jefe de sede la recibe vacía. Los socios, membresías y máquinas son de todas
    las sedes para la gerencia general y solo de su sede (sede_id) para un jefe de sede.
    """
    actividad = actividad_reciente() if general else []
    alcance = None if general else sede_id
    numeros_maquinas = maquinas.indicadores(alcance)
    return {
        "actividad_reciente": actividad,
        "estadisticas": estadisticas(numeros_maquinas["en_mantenimiento"]),
        **estadisticas_socios.panel(alcance),
        "maquinas": numeros_maquinas["maquinas"],
        "comunicados": comunicados.recientes(alcance),
    }
