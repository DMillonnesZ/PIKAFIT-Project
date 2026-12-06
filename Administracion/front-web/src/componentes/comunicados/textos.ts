import type { Comunicado } from "@/tipos/comunicados";
import { formatearFechaHora, formatearHace } from "@/utils/tiempo";

/** La fecha que importa según el estado: "Publicado hace 2 horas", "Se publica el 25 nov 2026, 09:00"… */
export function textoFecha(comunicado: Comunicado): string {
  const { estado, fecha_publicacion: publicacion, visible_hasta: hasta } = comunicado;
  if (estado === "programado" && publicacion) return `Se publica el ${formatearFechaHora(publicacion)}`;
  if (estado === "publicado" && publicacion) {
    return hasta ? `Visible hasta el ${formatearFechaHora(hasta)}` : `Publicado ${formatearHace(publicacion).toLowerCase()}`;
  }
  if (estado === "finalizado" && hasta) return `Terminó el ${formatearFechaHora(hasta)}`;
  if (estado === "archivado") return "Retirado de PikaFit";
  return `Creado ${formatearHace(comunicado.fecha_creacion).toLowerCase()}`;
}
