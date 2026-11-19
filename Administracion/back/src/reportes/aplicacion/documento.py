"""
Estructura común de un reporte y sus dos salidas: la pantalla (textos ya formateados) y los archivos Excel y PDF.

Un Documento tiene título, datos del encabezado (rango, sede, quién y cuándo), indicadores y tablas. Cada columna
dice su tipo, así el Excel guarda números y fechas de verdad (se pueden sumar y filtrar) y la pantalla y el PDF
muestran el mismo texto ("S/ 1,250.00", "24/11/2026").
"""
from dataclasses import dataclass, field
from datetime import date, datetime
from decimal import Decimal
from io import BytesIO
from typing import Any

from django.utils import timezone

from planes.dominio import textos
from socios.dominio import fechas

TEXTO, NUMERO, SOLES, FECHA, FECHA_HORA, PORCENTAJE = "texto", "numero", "soles", "fecha", "fecha_hora", "porcentaje"


@dataclass
class Columna:
    titulo: str
    tipo: str = TEXTO
    ancho: int = 18  # ancho de la columna en el Excel (caracteres)


@dataclass
class Tabla:
    titulo: str
    columnas: list[Columna]
    filas: list[list[Any]] = field(default_factory=list)


@dataclass
class Documento:
    titulo: str
    encabezado: list[tuple[str, str]]  # [("Rango", "01/11/2026 – 24/11/2026"), ("Sede", "Todas las sedes"), ...]
    indicadores: list[tuple[str, str]] = field(default_factory=list)  # [("Ingresos", "S/ 1,250.00"), ...]
    tablas: list[Tabla] = field(default_factory=list)


def formatear(valor: Any, tipo: str) -> str:
    """El texto que ven la pantalla y el PDF."""
    if valor is None or valor == "":
        return "—"
    if tipo == SOLES:
        return textos.soles(valor)
    if tipo == PORCENTAJE:
        return f"{valor}%"
    if tipo == NUMERO:
        return f"{valor:,}" if isinstance(valor, int) else str(valor)
    if tipo == FECHA and isinstance(valor, date):
        return fechas.texto(valor)
    if tipo == FECHA_HORA and isinstance(valor, datetime):
        return f"{timezone.localtime(valor):%d/%m/%Y %H:%M}"
    return str(valor)


def tabla_para_pantalla(tabla: Tabla, pagina: int = 1, por_pagina: int | None = None) -> dict[str, Any]:
    """Columnas y filas en texto, paginadas si se indica por_pagina."""
    total = len(tabla.filas)
    filas = tabla.filas
    datos: dict[str, Any] = {}
    if por_pagina:
        paginas = max(1, -(-total // por_pagina))
        pagina = min(max(pagina, 1), paginas)
        inicio = (pagina - 1) * por_pagina
        filas = tabla.filas[inicio:inicio + por_pagina]
        datos = {"pagina": pagina, "paginas": paginas, "por_pagina": por_pagina,
                 "desde": inicio + 1 if total else 0, "hasta": inicio + len(filas)}
    return {
        "titulo": tabla.titulo,
        "columnas": [{"titulo": c.titulo, "tipo": c.tipo} for c in tabla.columnas],
        "filas": [[formatear(valor, c.tipo) for valor, c in zip(fila, tabla.columnas)] for fila in filas],
        "total": total,
        **datos,
    }


# Excel
def a_excel(documento: Documento) -> bytes:
    from openpyxl import Workbook
    from openpyxl.styles import Alignment, Font, PatternFill
    from openpyxl.utils import get_column_letter

    negrita = Font(bold=True)
    cabecera = PatternFill("solid", fgColor="FCF400")
    formatos = {SOLES: '"S/" #,##0.00', FECHA: "dd/mm/yyyy", FECHA_HORA: "dd/mm/yyyy hh:mm", NUMERO: "#,##0"}

    libro = Workbook()
    hoja = libro.active
    hoja.title = "Resumen"
    hoja["A1"] = documento.titulo
    hoja["A1"].font = Font(bold=True, size=14)
    fila = 3
    for etiqueta, valor in documento.encabezado:
        hoja.cell(fila, 1, etiqueta).font = negrita
        hoja.cell(fila, 2, valor)
        fila += 1
    if documento.indicadores:
        fila += 1
        hoja.cell(fila, 1, "Indicadores").font = Font(bold=True, size=12)
        fila += 1
        for etiqueta, valor in documento.indicadores:
            hoja.cell(fila, 1, etiqueta)
            hoja.cell(fila, 2, valor).alignment = Alignment(horizontal="right")
            fila += 1
    hoja.column_dimensions["A"].width = 34
    hoja.column_dimensions["B"].width = 34

    usados = {"Resumen"}
    for tabla in documento.tablas:
        nombre = tabla.titulo[:31]
        for caracter in "[]:*?/\\":
            nombre = nombre.replace(caracter, "-")
        base, numero = nombre, 2
        while nombre in usados:
            nombre = f"{base[:28]} {numero}"
            numero += 1
        usados.add(nombre)
        hoja = libro.create_sheet(nombre)
        for indice, columna in enumerate(tabla.columnas, start=1):
            celda = hoja.cell(1, indice, columna.titulo)
            celda.font, celda.fill = negrita, cabecera
            hoja.column_dimensions[get_column_letter(indice)].width = columna.ancho
        for numero_fila, valores in enumerate(tabla.filas, start=2):
            for indice, (valor, columna) in enumerate(zip(valores, tabla.columnas), start=1):
                if isinstance(valor, datetime):
                    valor = timezone.localtime(valor).replace(tzinfo=None)  # Excel no guarda zona horaria
                elif isinstance(valor, Decimal):
                    valor = float(valor)
                elif columna.tipo == PORCENTAJE and valor is not None:
                    valor = valor / 100
                celda = hoja.cell(numero_fila, indice, valor)
                if columna.tipo == PORCENTAJE:
                    celda.number_format = "0%"
                elif columna.tipo in formatos:
                    celda.number_format = formatos[columna.tipo]
        hoja.freeze_panes = "A2"
        if tabla.filas:
            hoja.auto_filter.ref = hoja.dimensions

    salida = BytesIO()
    libro.save(salida)
    return salida.getvalue()


# PDF
def a_pdf(documento: Documento) -> bytes:
    from reportlab.lib import colors
    from reportlab.lib.pagesizes import A4, landscape
    from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
    from reportlab.lib.units import mm
    from reportlab.platypus import Paragraph, SimpleDocTemplate, Spacer, Table, TableStyle

    ancho_maximo = max((len(t.columnas) for t in documento.tablas), default=0)
    pagina = landscape(A4) if ancho_maximo > 6 else A4
    salida = BytesIO()
    pdf = SimpleDocTemplate(salida, pagesize=pagina, leftMargin=14 * mm, rightMargin=14 * mm, topMargin=14 * mm,
                            bottomMargin=14 * mm, title=documento.titulo, author="PikaFit")
    estilos = getSampleStyleSheet()
    titulo = ParagraphStyle("titulo", parent=estilos["Title"], alignment=0, fontSize=18, spaceAfter=4)
    subtitulo = ParagraphStyle("subtitulo", parent=estilos["Heading2"], fontSize=12, spaceBefore=10, spaceAfter=6)
    normal = ParagraphStyle("normal", parent=estilos["Normal"], fontSize=8.5, leading=11)
    gris = ParagraphStyle("gris", parent=normal, textColor=colors.HexColor("#555555"))

    def escapar(texto: str) -> str:
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    ancho_util = pagina[0] - 28 * mm
    elementos: list[Any] = [Paragraph(escapar(documento.titulo), titulo)]
    elementos.append(Paragraph(" · ".join(f"<b>{escapar(e)}:</b> {escapar(v)}" for e, v in documento.encabezado),
                               gris))
    if documento.indicadores:
        elementos.append(Spacer(1, 6))
        celdas = [[Paragraph(f"{escapar(e)}<br/><font size=13><b>{escapar(v)}</b></font>", normal)
                   for e, v in documento.indicadores[i:i + 4]] for i in range(0, len(documento.indicadores), 4)]
        for fila in celdas:
            fila.extend([""] * (4 - len(fila)))
        cuadro = Table(celdas, colWidths=[ancho_util / 4] * 4)
        cuadro.setStyle(TableStyle([
            ("BOX", (0, 0), (-1, -1), 0.5, colors.HexColor("#DDDDDD")),
            ("INNERGRID", (0, 0), (-1, -1), 0.5, colors.HexColor("#DDDDDD")),
            ("TOPPADDING", (0, 0), (-1, -1), 6), ("BOTTOMPADDING", (0, 0), (-1, -1), 6),
        ]))
        elementos.append(cuadro)

    for tabla in documento.tablas:
        elementos.append(Paragraph(escapar(tabla.titulo), subtitulo))
        if not tabla.filas:
            elementos.append(Paragraph("Sin datos en este rango.", gris))
            continue
        pesos = [c.ancho for c in tabla.columnas]
        anchos = [ancho_util * peso / sum(pesos) for peso in pesos]
        datos = [[Paragraph(f"<b>{escapar(c.titulo)}</b>", normal) for c in tabla.columnas]]
        datos += [[Paragraph(escapar(formatear(valor, c.tipo)), normal) for valor, c in zip(fila, tabla.columnas)]
                  for fila in tabla.filas]
        cuadro = Table(datos, colWidths=anchos, repeatRows=1)
        estilo = [
            ("BACKGROUND", (0, 0), (-1, 0), colors.HexColor("#FCF400")),
            ("LINEBELOW", (0, 0), (-1, -1), 0.25, colors.HexColor("#DDDDDD")),
            ("VALIGN", (0, 0), (-1, -1), "TOP"),
            ("TOPPADDING", (0, 0), (-1, -1), 3), ("BOTTOMPADDING", (0, 0), (-1, -1), 3),
        ]
        estilo += [("BACKGROUND", (0, i), (-1, i), colors.HexColor("#F6F6F6")) for i in range(2, len(datos), 2)]
        cuadro.setStyle(TableStyle(estilo))
        elementos.append(cuadro)

    def pie(lienzo, _documento):
        lienzo.saveState()
        lienzo.setFont("Helvetica", 7.5)
        lienzo.setFillColor(colors.HexColor("#777777"))
        lienzo.drawString(14 * mm, 8 * mm, f"PikaFit · {documento.titulo}")
        lienzo.drawRightString(pagina[0] - 14 * mm, 8 * mm, f"Página {lienzo.getPageNumber()}")
        lienzo.restoreState()

    pdf.build(elementos, onFirstPage=pie, onLaterPages=pie)
    return salida.getvalue()
