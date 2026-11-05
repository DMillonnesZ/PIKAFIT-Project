import { useOutletContext } from "react-router-dom";
import type { RespuestaRecuperacion, RespuestaVerificacion } from "@/tipos/autenticacion";

/**
 * recuperacion: olvidó su contraseña (pide el código en el paso 1).
 * activacion: cuenta nueva creada desde el panel; el código ya le llegó por correo al registrarla (HU-007).
 */
export type ModoFlujo = "recuperacion" | "activacion";

/** Lo que FlujoRecuperacion (el padre) comparte con sus pasos. */
export interface ContextoRecuperacion {
  modo: ModoFlujo;
  /** Correo al que se envió el código (vacío si todavía no se pidió). */
  correo: string;
  /** Minutos que dura el código, según el back. */
  vigenciaMinutos: number;
  /** Momento (ms) desde el que se puede pedir otro código. */
  reenvioDisponibleEn: number;
  /** Autorización para cambiar la contraseña: solo en memoria, nunca en la URL ni en el navegador. */
  token: string | null;
  codigoEnviado: (correo: string, respuesta: RespuestaRecuperacion) => void;
  codigoVerificado: (respuesta: RespuestaVerificacion) => void;
}

/** Atajo para que cada paso lea lo que guarda el padre. */
export function useRecuperacion(): ContextoRecuperacion {
  return useOutletContext<ContextoRecuperacion>();
}
