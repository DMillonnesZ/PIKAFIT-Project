"""
Reportes del gimnasio: los datos de cada pestaña y la descarga en Excel o PDF (con copia del archivo generado).
No conoce HTTP: recibe datos validados y lanza excepciones de dominio.

- Alcance por sede: la gerencia general ve todas las sedes o elige una; un jefe de sede, solo la
  suya. Actividad y Personal son de toda la empresa: solo para la gerencia general.
- Asistencias además filtra por plan y por estado del socio (reportes/aplicacion/asistencias.py).
- Cada descarga se guarda (archivo y datos) y queda en la bitácora; "Reportes recientes" la lista para volver a
  bajarla tal como salió ese día.
"""
import logging
import secrets
from pathlib import Path
from typing import Any

from django.conf import settings

from bitacora.aplicacion import services as bitacora
from bitacora.persistencia.models import TipoEvento
from core.excepciones import RecursoNoEncontrado, SinPermiso
from core.identificadores import extraer_codigo
from cuenta.aplicacion.alcance import es_general
from maquinas.aplicacion import services as maquinas

from reportes.aplicacion import asistencias, datos, documento
from reportes.dominio import actividad
from reportes.dominio.constantes import (
    CARPETA_ARCHIVOS,
    NOMBRES_REPORTE,
    SOLO_GENERAL,
    TAMANOS_DESCARGAS,
    TAMANOS_PAGINA,
    Formato,
    Rango,
    Tipo,
)
from reportes.persistencia.models import ReporteGenerado
from reportes.dominio.rango import resolver

registro = logging.getLogger("reportes")

PANTALLAS = {Tipo.RESUMEN: datos.resumen, Tipo.SOCIOS: datos.socios, Tipo.VENTAS: datos.ventas,
             Tipo.ASISTENCIAS: asistencias.asistencias, Tipo.ACTIVIDAD: datos.actividad, Tipo.PERSONAL: datos.personal,
             Tipo.INSTALACIONES: datos.instalaciones}
DOCUMENTOS = {Tipo.RESUMEN: datos.documento_resumen, Tipo.SOCIOS: datos.documento_socios,
              Tipo.VENTAS: datos.documento_ventas, Tipo.ASISTENCIAS: asistencias.documento_asistencias,
              Tipo.ACTIVIDAD: datos.documento_actividad, Tipo.PERSONAL: datos.documento_personal,
              Tipo.INSTALACIONES: datos.documento_instalaciones}
# Filtros propios de una pestaña (además del rango y la sede)
FILTROS_EXTRA = {Tipo.ASISTENCIAS: ("plan", "estado"), Tipo.ACTIVIDAD: ("modulo", "accion", "responsable", "registro")}


def _extra(tipo, filtros: dict[str, Any]) -> dict[str, Any]:
    return {clave: filtros.get(clave) or "" for clave in FILTROS_EXTRA.get(tipo, ())}
TIPOS_ARCHIVO = {Formato.EXCEL: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                 Formato.PDF: "application/pdf"}


def _carpeta() -> Path:
    ruta = Path(settings.MEDIA_ROOT) / CARPETA_ARCHIVOS
    ruta.mkdir(parents=True, exist_ok=True)
    return ruta


def _permitido(tipo: str, cuenta) -> None:
    if tipo in SOLO_GENERAL and not es_general(cuenta):
        raise SinPermiso("Este reporte es de toda la empresa: solo lo ve la gerencia general.")


def opciones(cuenta) -> dict[str, Any]:
    general = es_general(cuenta)
    return {
        "tipos": [{"valor": v, "texto": t} for v, t in Tipo.choices if general or v not in SOLO_GENERAL],
        "rangos": [{"valor": v, "texto": t} for v, t in Rango.choices],
        "formatos": [{"valor": v, "texto": t} for v, t in Formato.choices],
        "tamanos_pagina": list(TAMANOS_PAGINA),
        # Filtros de la bitácora (pestaña Actividad, solo la gerencia general)
        "modulos": actividad.opciones() if general else [],
    }


def consultar(tipo: str, filtros: dict[str, Any], cuenta) -> dict[str, Any]:
    """Los datos de una pestaña: tarjetas, gráficas y tabla (paginada)."""
    _permitido(tipo, cuenta)
    rango = resolver(filtros["rango"], filtros.get("desde"), filtros.get("hasta"))
    sede_id = maquinas.sede_de_consulta(cuenta, filtros.get("sede"))
    resultado = PANTALLAS[Tipo(tipo)](sede_id, rango, pagina=filtros.get("pagina", 1),
                                      por_pagina=filtros.get("por_pagina") or TAMANOS_PAGINA[0],
                                      **_extra(Tipo(tipo), filtros))
    sin_rango = tipo == Tipo.INSTALACIONES
    # El historial de un registro (Actividad) es completo: no depende del rango
    texto = "Estado actual" if sin_rango else "Todo el historial" if resultado.get("registro") else rango.texto
    return {**resultado, "rango": {"desde": rango.desde, "hasta": rango.hasta, "texto": texto}}


def generar(datos_descarga: dict[str, Any], cuenta) -> ReporteGenerado:
    """Arma el archivo, guarda la copia y su registro, y lo anota en la bitácora."""
    tipo, formato = Tipo(datos_descarga["tipo"]), Formato(datos_descarga["formato"])
    _permitido(tipo, cuenta)
    rango = resolver(datos_descarga["rango"], datos_descarga.get("desde"), datos_descarga.get("hasta"))
    sede_id = None if tipo in SOLO_GENERAL else maquinas.sede_de_consulta(cuenta, datos_descarga.get("sede"))
    doc = DOCUMENTOS[tipo](sede_id, rango, cuenta, **_extra(tipo, datos_descarga))
    contenido = documento.a_excel(doc) if formato == Formato.EXCEL else documento.a_pdf(doc)
    nombre_archivo = f"{secrets.token_hex(16)}.{formato}"
    ruta = _carpeta() / nombre_archivo
    ruta.write_bytes(contenido)

    sin_rango = tipo == Tipo.INSTALACIONES
    reporte = ReporteGenerado(
        tipo=tipo, formato=formato, nombre=NOMBRES_REPORTE[tipo],
        desde=None if sin_rango else rango.desde, hasta=None if sin_rango else rango.hasta,
        sede_id=sede_id, sede_nombre=datos._alcance_texto(sede_id), archivo=nombre_archivo, tamano=len(contenido),
        generado_por=cuenta.codigo, generado_por_nombre=cuenta.nombre_completo,
    )
    try:
        reporte.save()
        bitacora.registrar(TipoEvento.DESCARGA_REPORTE, cuenta, reporte.codigo, "",
                           f"{reporte.nombre[0].lower()}{reporte.nombre[1:]} ({formato.label})")
    except Exception:
        ruta.unlink(missing_ok=True)
        if reporte.pk:
            ReporteGenerado.objects.filter(pk=reporte.pk).delete()
        raise
    registro.info("Reporte %s (%s) generado por %s", tipo, formato, cuenta.codigo)
    return reporte


def _de_alcance(cuenta):
    """General: todos. De sede: los de su sede (Actividad y Personal no los puede generar)."""
    if es_general(cuenta):
        return ReporteGenerado.objects.all()
    return ReporteGenerado.objects.filter(sede_id=cuenta.sede_id)


def descargas(cuenta, pagina: int = 1, por_pagina: int = TAMANOS_DESCARGAS[0]) -> dict[str, Any]:
    reportes = _de_alcance(cuenta).order_by("-fecha")
    total = reportes.count()
    paginas = max(1, -(-total // por_pagina))
    pagina = min(max(pagina, 1), paginas)
    inicio = (pagina - 1) * por_pagina
    resultados = list(reportes[inicio:inicio + por_pagina])
    return {"resultados": resultados, "total": total, "pagina": pagina, "paginas": paginas,
            "por_pagina": por_pagina, "desde": inicio + 1 if total else 0, "hasta": inicio + len(resultados)}


def archivo(identificador, cuenta) -> tuple[Path, str, str]:
    """(ruta, nombre para guardar, tipo MIME) de un reporte ya generado."""
    codigo = extraer_codigo(identificador)
    reporte = _de_alcance(cuenta).filter(codigo=codigo).first() if codigo else None
    ruta = _carpeta() / reporte.archivo if reporte else None
    if reporte is None or not ruta.is_file():
        raise RecursoNoEncontrado("El reporte ya no está disponible.")
    fechas_texto = f"-{reporte.desde:%Y%m%d}-{reporte.hasta:%Y%m%d}" if reporte.desde and reporte.hasta else ""
    nombre = f"pikafit-{reporte.tipo}{fechas_texto}.{reporte.formato}"
    return ruta, nombre, TIPOS_ARCHIVO[Formato(reporte.formato)]


def formato_tamano(bytes_: int) -> str:
    return f"{bytes_ / 1024:.0f} KB" if bytes_ < 1024 * 1024 else f"{bytes_ / 1024 / 1024:.1f} MB"
