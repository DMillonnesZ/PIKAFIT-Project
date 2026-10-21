import { createContext } from "react";
import type { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Administrador, PeticionInicioSesion } from "@/tipos/autenticacion";

/**
 * - verificando: hay un token guardado y se está consultando la sesión (al abrir o recargar)
 * - conectado: hay una cuenta con sesión activa
 * - desconectado: no hay sesión
 * - error: no se pudo consultar la sesión (sin conexión o falla del servidor)
 */
export type EstadoSesion = "verificando" | "conectado" | "desconectado" | "error";

export interface ValorSesion {
  administrador: Administrador | null;
  estado: EstadoSesion;
  /** Motivo cuando estado es "error"; la app muestra la página de error con "Reintentar". */
  error: ErrorApi | null;
  /** true cuando la sesión venció mientras se usaba; el login muestra "Tu sesión venció". */
  sesionVencida: boolean;
  /** Lanza ErrorApi si falla: la página de login decide cómo mostrarlo. */
  iniciarSesion: (datos: PeticionInicioSesion) => Promise<void>;
  cerrarSesion: () => Promise<void>;
  reintentar: () => void;
}

export const SesionContexto = createContext<ValorSesion | null>(null);