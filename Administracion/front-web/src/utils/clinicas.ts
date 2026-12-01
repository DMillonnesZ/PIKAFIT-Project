import type { Clinica } from "@/tipos/clinicas";

export type TonoClinica = "activa" | "sinServicio" | "inactiva";

/**
 * Estado que se muestra de una clínica: desactivada por la gerencia, activa y atendiendo según su horario, o activa
 * pero fuera de su horario (el socio la ve "sin servicio").
 */
export function estadoClinica(clinica: Pick<Clinica, "activa" | "abierta_ahora">): { texto: string; tono: TonoClinica } {
  if (!clinica.activa) return { texto: "Inactiva", tono: "inactiva" };
  return clinica.abierta_ahora ? { texto: "Activa", tono: "activa" } : { texto: "Sin servicio", tono: "sinServicio" };
}
