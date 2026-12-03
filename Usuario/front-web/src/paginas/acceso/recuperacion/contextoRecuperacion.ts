import { useOutletContext } from "react-router-dom";

/**
 * recuperacion: olvidó su contraseña (pide el código en el paso 1).
 * activacion: el gimnasio lo inscribió y el código ya le llegó en el correo de bienvenida.
 */
export type ModoFlujo = "recuperacion" | "activacion";

/** Lo que FlujoRecuperacion (el padre) comparte con sus pasos. */
export interface ContextoRecuperacion {
  modo: ModoFlujo;
  /** Correo al que se envió el código (vacío si todavía no se pidió). */
  correo: string;
  /** Autorización para crear o cambiar la contraseña: solo en memoria, nunca en la URL ni en el navegador. */
  autorizacion: string | null;
  codigoEnviado: (correo: string) => void;
  codigoVerificado: (correo: string, autorizacion: string) => void;
}

/** Atajo para que cada paso lea lo que guarda el padre. */
export function useRecuperacion(): ContextoRecuperacion {
  return useOutletContext<ContextoRecuperacion>();
}
