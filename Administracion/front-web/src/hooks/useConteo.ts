import { useEffect, useRef, useState } from "react";

/** Lo que tarda un número en llegar a su valor al cargar (los indicadores y el centro de la dona). */
export const DURACION_CONTEO_MS = 900;

const MOVIMIENTO_REDUCIDO = "(prefers-reduced-motion: reduce)";

/**
 * El número sube desde 0 (o desde el valor anterior) hasta el objetivo, con frenado al final. Si la persona pidió
 * menos movimiento en su sistema, salta directo al valor. Devuelve el valor con los mismos decimales del objetivo.
 */
export function useConteo(objetivo: number, duracion: number = DURACION_CONTEO_MS): number {
  const [actual, setActual] = useState(0);
  const desde = useRef(0);

  useEffect(() => {
    const total = window.matchMedia?.(MOVIMIENTO_REDUCIDO).matches ? 0 : duracion;
    const origen = desde.current;
    const inicio = performance.now();
    let cuadro = requestAnimationFrame(function paso(ahora) {
      const avance = total === 0 ? 1 : Math.min(1, (ahora - inicio) / total);
      const suavizado = 1 - (1 - avance) ** 3;
      const valor = avance === 1 ? objetivo : origen + (objetivo - origen) * suavizado;
      desde.current = valor;
      setActual(valor);
      if (avance < 1) cuadro = requestAnimationFrame(paso);
    });
    return () => cancelAnimationFrame(cuadro);
  }, [objetivo, duracion]);

  const decimales = Number.isInteger(objetivo) ? 0 : Math.min(2, String(objetivo).split(".")[1]?.length ?? 0);
  const factor = 10 ** decimales;
  return Math.round(actual * factor) / factor;
}
