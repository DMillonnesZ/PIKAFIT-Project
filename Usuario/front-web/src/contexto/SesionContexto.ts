import { createContext } from "react";
import type { ErrorApi } from "@/servicios/http/ErrorApi";
import type { PeticionInicioSesion, Socio } from "@/tipos/autenticacion";

/**
 * - verificando: hay un token guardado y se está consultando la sesión (al abrir o recargar)
 * - conectado: hay un socio con sesión activa
 * - desconectado: no hay sesión
 * - error: no se pudo consultar la sesión (sin conexión o falla del servidor)
 */
export type EstadoSesion = "verificando" | "conectado" | "desconectado" | "error";

export interface ValorSesion {
  socio: Socio | null;
  estado: EstadoSesion;
  /** Motivo cuando estado es "error"; la app muestra la página de error con "Reintentar". */
  error: ErrorApi | null;
  /** true cuando la sesión venció mientras se usaba; el login muestra "Tu sesión venció". */
  sesionVencida: boolean;
  /** true tras cerrar sesión con el botón: el siguiente ingreso va al inicio, no a la última pantalla vista. */
  sesionCerrada: boolean;
  /** Lanzan ErrorApi si fallan: la página de login decide cómo mostrarlo. */
  iniciarSesion: (datos: PeticionInicioSesion) => Promise<void>;
  iniciarConGoogle: (idToken: string) => Promise<void>;
  /** La activación ya abrió la sesión en el back: solo se registra al socio conectado. */
  sesionAbierta: (socio: Socio) => void;
  cerrarSesion: () => Promise<void>;
  /** Vuelve a pedir los pendientes del socio (por ejemplo, cuando la clínica registra su atención). */
  actualizarSocio: () => Promise<void>;
  reintentar: () => void;
}

export const SesionContexto = createContext<ValorSesion | null>(null);
