import imagen403 from "@/assets/imagenes/errores/error-403.webp";
import imagen404 from "@/assets/imagenes/errores/error-404.webp";
import imagen500 from "@/assets/imagenes/errores/error-500.webp";
import imagen503 from "@/assets/imagenes/errores/error-503.webp";
import imagenSinConexion from "@/assets/imagenes/errores/error-sin-conexion.webp";
import type { ErrorApi } from "@/servicios/http/ErrorApi";

export type TipoError = "404" | "403" | "500" | "503" | "sin-conexion";

interface ConfigError {
  /** Texto grande (404, 500…). */
  codigo: string;
  /** Palabra amarilla debajo del código. */
  etiqueta: string;
  titulo: string;
  /** {ruta} se reemplaza por la dirección visitada y "Pikafit" se resalta. */
  mensaje: string;
  imagen: string;
  /** Si la pantalla ofrece "Reintentar" (el problema puede pasar solo). */
  reintentable: boolean;
}

/** Cada error con su propia pantalla: la tabla del diseño convertida en datos. */
export const CONFIG_ERRORES: Record<TipoError, ConfigError> = {
  "404": {
    codigo: "404",
    etiqueta: "ERROR",
    titulo: "Página no encontrada.",
    mensaje: "La dirección {ruta} no existe en el portal de Pikafit. Revisa el enlace o vuelve al inicio.",
    imagen: imagen404,
    reintentable: false,
  },
  "403": {
    codigo: "403",
    etiqueta: "ERROR",
    titulo: "Acceso restringido.",
    mensaje:
      "Tu cuenta no tiene permiso para ver esta sección. Si crees que es un error, comunícate con tu jefe o con la gerencia del gimnasio.",
    imagen: imagen403,
    reintentable: false,
  },
  "500": {
    codigo: "500",
    etiqueta: "ERROR",
    titulo: "Algo salió mal.",
    mensaje: "Tuvimos un problema al procesar tu solicitud en Pikafit. Intenta de nuevo en unos minutos.",
    imagen: imagen500,
    reintentable: true,
  },
  "503": {
    codigo: "503",
    etiqueta: "ERROR",
    titulo: "Servicio no disponible.",
    mensaje: "Pikafit está en mantenimiento o con mucha demanda. Vuelve a intentarlo en unos minutos.",
    imagen: imagen503,
    reintentable: true,
  },
  "sin-conexion": {
    codigo: "SIN",
    etiqueta: "CONEXIÓN",
    titulo: "No pudimos conectarnos.",
    mensaje:
      "No logramos comunicarnos con el servidor de Pikafit. Revisa tu internet: en cuanto vuelva, lo intentamos de nuevo solos.",
    imagen: imagenSinConexion,
    reintentable: true,
  },
};

/** Elige la pantalla de error según lo que respondió (o no respondió) el back. */
export function tipoDeError(error: ErrorApi): TipoError {
  if (error.sinRespuesta) return "sin-conexion";
  if (error.status === 403) return "403";
  if (error.status === 404) return "404";
  if (error.status === 503) return "503";
  return "500";
}

/**
 * Error al cargar los datos de una pantalla que sí existe. Un 404 aquí no es una dirección mal escrita por la
 * persona sino un recurso que el back no encontró: se muestra como "Algo salió mal" (500), con su id de solicitud.
 */
export function tipoDeErrorDeCarga(error: ErrorApi): TipoError {
  const tipo = tipoDeError(error);
  return tipo === "404" ? "500" : tipo;
}
