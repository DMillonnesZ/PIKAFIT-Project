import { useOutletContext } from "react-router-dom";
import type { RespuestaRecuperacion, RespuestaVerificacion } from "@/tipos/autenticacion";

/** Lo que FlujoRecuperacion (el padre) comparte con sus pasos. */
export interface ContextoRecuperacion {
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
