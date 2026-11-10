import { useEffect, useRef, useState } from "react";

/**
 * Ancho real (en px) del elemento que recibe la referencia; se actualiza al cambiar el tamaño de la ventana o del
 * bloque. Las gráficas lo usan para dibujar a escala 1:1, así el texto mide siempre lo mismo.
 */
export function useAncho<T extends HTMLElement>(inicial = 600) {
  const referencia = useRef<T>(null);
  const [ancho, setAncho] = useState(inicial);

  useEffect(() => {
    const elemento = referencia.current;
    if (!elemento) return;
    const observador = new ResizeObserver(([entrada]) => {
      const medido = Math.floor(entrada.contentRect.width);
      if (medido > 0) setAncho(medido);
    });
    observador.observe(elemento);
    return () => observador.disconnect();
  }, []);

  return [referencia, ancho] as const;
}
