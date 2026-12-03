import type { Socio } from "@/tipos/autenticacion";

/**
 * Chequeo general completo: sin pendientes (se atendió en una clínica afiliada y tiene resultados vigentes).
 * Solo entonces "Continuar" lleva al espacio del socio. Es la misma regla con la que el back abre esas rutas.
 */
export function chequeoCompleto(socio: Socio | null): boolean {
  return socio !== null && socio.pendientes.length === 0;
}
