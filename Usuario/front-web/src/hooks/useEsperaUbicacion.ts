import { useEffect, useState } from "react";
import { useUbicacion } from "./useUbicacion";

/** Si el navegador aún no responde con la ubicación, se consulta sin ella (desde la sede) pasado este tiempo. */
const ESPERA_UBICACION_MS = 4_000;

/**
 * true mientras conviene esperar la ubicación antes de consultar al back: se está revisando el permiso o se espera la
 * primera lectura del GPS (como máximo ESPERA_UBICACION_MS). Así no se muestra primero lo medido desde la sede y un
 * instante después otra cosa.
 *
 * @param pidePermiso la pantalla pide el permiso al entrar: también se espera mientras aún no lo pidió
 */
export function useEsperaUbicacion(pidePermiso = false): boolean {
  const { estado } = useUbicacion();
  const [vencida, setVencida] = useState(false);

  useEffect(() => {
    const reloj = window.setTimeout(() => setVencida(true), ESPERA_UBICACION_MS);
    return () => window.clearTimeout(reloj);
  }, []);

  const pendiente = estado === "verificando" || estado === "buscando" || (pidePermiso && estado === "sin_pedir");
  return pendiente && !vencida;
}
