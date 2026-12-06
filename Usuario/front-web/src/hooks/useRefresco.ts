import { useEffect, useState } from "react";

/** Entre dos refrescos por volver a la pestaña pasan al menos estos milisegundos (focus y visibilitychange llegan juntos). */
const PAUSA_MINIMA_MS = 2000;

/**
 * Número que sube cada vez que conviene volver a pedir los datos, para que la pantalla se actualice sin recargar:
 * - al volver a la pestaña o a la ventana (otra persona pudo cambiar algo mientras tanto);
 * - cada `cadaMs` milisegundos mientras la pestaña está a la vista (null: sin repetir).
 * Se usa como dependencia del efecto que consulta la API.
 */
export function useRefresco(cadaMs: number | null): number {
  const [refresco, setRefresco] = useState(0);

  useEffect(() => {
    let ultimo = Date.now();
    const alVolver = () => {
      if (document.visibilityState !== "visible" || Date.now() - ultimo < PAUSA_MINIMA_MS) return;
      ultimo = Date.now();
      setRefresco((valor) => valor + 1);
    };
    document.addEventListener("visibilitychange", alVolver);
    window.addEventListener("focus", alVolver);
    return () => {
      document.removeEventListener("visibilitychange", alVolver);
      window.removeEventListener("focus", alVolver);
    };
  }, []);

  useEffect(() => {
    if (cadaMs === null) return;
    const reloj = window.setInterval(() => {
      if (document.visibilityState === "visible") setRefresco((valor) => valor + 1);
    }, cadaMs);
    return () => window.clearInterval(reloj);
  }, [cadaMs]);

  return refresco;
}
