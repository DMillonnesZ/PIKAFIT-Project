import { createContext, useContext } from "react";

/**
 * Aviso "¡ACTIVA TU CUENTA!" del acceso (lo pide el login y lo dibuja LayoutAcceso, sobre la foto):
 * - activar: el correo está inscrito pero la cuenta aún no se activó.
 * - no-socio: el correo no está inscrito en PikaFit.
 */
export type Aviso = { tipo: "activar"; correo: string } | { tipo: "no-socio" };

export const AvisoAccesoContexto = createContext<((aviso: Aviso) => void) | null>(null);

/** Muestra el aviso del acceso; solo funciona dentro de LayoutAcceso. */
export function useMostrarAviso(): (aviso: Aviso) => void {
  const mostrar = useContext(AvisoAccesoContexto);
  if (!mostrar) throw new Error("useMostrarAviso debe usarse dentro de <LayoutAcceso>");
  return mostrar;
}
