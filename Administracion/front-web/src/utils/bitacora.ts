import { RUTAS } from "@/rutas/rutas";

/**
 * Historial de un registro (plan, clínica, comunicado, máquina…): la pestaña Actividad de Reportes filtrada por ese
 * registro, con todas sus fechas. Solo la ve la gerencia general.
 */
export function rutaHistorial(identificador: string): string {
  return `${RUTAS.reportes}?pestana=actividad&registro=${encodeURIComponent(identificador)}`;
}
