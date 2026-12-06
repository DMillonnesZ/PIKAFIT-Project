import { reportesServicio } from "@/servicios/reportesServicio";
import type { ReporteGenerado } from "@/tipos/reportes";

/** Baja el archivo de un reporte generado y lo guarda como "pikafit-ventas-20261101-20261124.xlsx". */
export async function guardarReporte(reporte: ReporteGenerado): Promise<void> {
  const archivo = await reportesServicio.archivo(reporte.identificador);
  const fechas = reporte.rango_texto.match(/\d{2}\/\d{2}\/\d{4}/g) ?? [];
  const sufijo = fechas.map((fecha) => fecha.split("/").reverse().join("")).join("-");
  const url = URL.createObjectURL(archivo);
  const enlace = document.createElement("a");
  enlace.href = url;
  enlace.download = `pikafit-${reporte.tipo}${sufijo ? `-${sufijo}` : ""}.${reporte.formato}`;
  document.body.append(enlace);
  enlace.click();
  enlace.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}
