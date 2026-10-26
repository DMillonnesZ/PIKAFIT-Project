import type { ErrorApi } from "@/servicios/http/ErrorApi";
import { formatearEspera } from "./tiempo";

/** Texto final de una alerta: si el back pidió esperar (429), dice cuánto. */
export function mensajeParaMostrar(error: ErrorApi): string {
  if (error.codigo === "INTENTOS_AGOTADOS" && error.reintentarEn) {
    return `Hiciste demasiados intentos fallidos. Por seguridad, podrás intentarlo de nuevo en ${formatearEspera(error.reintentarEn)} o restablecer tu contraseña ahora.`;
  }
  if (error.codigo === "DEMASIADAS_SOLICITUDES" && error.reintentarEn) {
    return `Hiciste demasiadas solicitudes. Podrás intentarlo de nuevo en ${formatearEspera(error.reintentarEn)}.`;
  }
  return error.message;
}
