import type { CodigoError } from "@/tipos/api";

/** Texto cuando no hay un mensaje mejor que mostrar. */
const MENSAJE_POR_DEFECTO = "Ocurrió un error inesperado. Intenta de nuevo en unos minutos.";

/**
 * Textos propios del front. Se usan cuando el back no responde (sin conexión, tiempo agotado)
 * y en los errores 5xx, para no mostrar nunca un detalle técnico del servidor.
 * En los 4xx se muestra el "message" del back, que ya viene pensado para el usuario.
 */
const MENSAJES_ERROR: Partial<Record<CodigoError, string>> = {
  SIN_CONEXION: "No pudimos comunicarnos con el servidor. Revisa tu internet e inténtalo de nuevo.",
  TIEMPO_AGOTADO: "El servidor tardó demasiado en responder. Inténtalo de nuevo.",
  ERROR_INTERNO: "Tuvimos un problema al procesar tu solicitud. Intenta de nuevo en unos minutos.",
  SERVICIO_NO_DISPONIBLE:
    "El servicio no está disponible en este momento. Vuelve a intentarlo en unos minutos.",
  DEMASIADAS_SOLICITUDES:
    "Has realizado demasiadas solicitudes. Espera un momento e inténtalo de nuevo.",
  NO_AUTENTICADO: "Debes iniciar sesión para continuar.",
  SESION_INVALIDA: "Tu sesión venció. Inicia sesión de nuevo.",
  SIN_PERMISO: "No tienes permiso para realizar esta acción.",
  NO_ENCONTRADO: "No encontramos lo que buscabas.",
  ARCHIVO_MUY_GRANDE: "El archivo es demasiado grande. Elige uno más liviano.",
};

export function mensajeDe(codigo: CodigoError): string {
  return MENSAJES_ERROR[codigo] ?? MENSAJE_POR_DEFECTO;
}
