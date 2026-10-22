/**
 * Dónde viven los tokens:
 * - Acceso: solo en memoria (una variable). Dura poco y se pierde al recargar la página; no pasa
 *   nada, porque se pide otro con el de renovación.
 * - Renovación: en sessionStorage. Sobrevive a una recarga, pero se borra al cerrar la pestaña.
 * Nunca en localStorage: ahí quedaría guardado aunque se cierre el navegador.
 */
const CLAVE_RENOVACION = "pikafit.token_renovacion";

let tokenAcceso: string | null = null;

export const almacenTokens = {
  obtenerAcceso(): string | null {
    return tokenAcceso;
  },

  obtenerRenovacion(): string | null {
    try {
      return sessionStorage.getItem(CLAVE_RENOVACION);
    } catch {
      return null; // Navegación privada o almacenamiento bloqueado
    }
  },

  guardarSesion(acceso: string, renovacion: string): void {
    tokenAcceso = acceso;
    try {
      sessionStorage.setItem(CLAVE_RENOVACION, renovacion);
    } catch {
      // Sin almacenamiento: la sesión dura hasta recargar la página
    }
  },

  guardarAcceso(acceso: string): void {
    tokenAcceso = acceso;
  },

  limpiar(): void {
    tokenAcceso = null;
    try {
      sessionStorage.removeItem(CLAVE_RENOVACION);
    } catch {
      // Nada que limpiar
    }
  },
};