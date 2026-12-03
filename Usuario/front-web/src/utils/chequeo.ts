import { RUTAS } from "@/rutas/rutas";
import type { Socio } from "@/tipos/autenticacion";

/**
 * Chequeo general completo: sin pendientes (se atendió en una clínica afiliada y tiene resultados vigentes).
 * Solo entonces "Continuar" lleva al espacio del socio. Es la misma regla con la que el back abre esas rutas.
 */
export function chequeoCompleto(socio: Socio | null): boolean {
  return socio !== null && socio.pendientes.length === 0;
}

/**
 * A dónde entra el socio al abrir la app o iniciar sesión: con el chequeo completo, directo a su espacio (Rutina);
 * si no, a las clínicas para terminarlo.
 */
export function inicioDelSocio(socio: Socio | null): string {
  return chequeoCompleto(socio) ? RUTAS.rutina : RUTAS.inicio;
}
