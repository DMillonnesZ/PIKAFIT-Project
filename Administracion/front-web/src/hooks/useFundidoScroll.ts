import { useEffect, useState, type RefObject } from "react";

/** Bordes de una lista con scroll que tienen contenido escondido detrás. */
export type Fundido = "ninguno" | "arriba" | "abajo" | "ambos";

const TOLERANCIA = 2; // px: evita parpadeos por redondeo del navegador

function calcular(elemento: HTMLElement): Fundido {
  const hayArriba = elemento.scrollTop > TOLERANCIA;
  const hayAbajo = elemento.scrollTop + elemento.clientHeight < elemento.scrollHeight - TOLERANCIA;
  if (hayArriba && hayAbajo) return "ambos";
  if (hayArriba) return "arriba";
  if (hayAbajo) return "abajo";
  return "ninguno";
}

/**
 * Indica en qué bordes de un elemento con scroll queda contenido oculto,
 * para difuminar solo esos bordes. Se recalcula al desplazarse y al cambiar de tamaño.
 */
export function useFundidoScroll<T extends HTMLElement>(ref: RefObject<T | null>): Fundido {
  const [fundido, setFundido] = useState<Fundido>("ninguno");

  useEffect(() => {
    const elemento = ref.current;
    if (!elemento) return;

    const actualizar = () => setFundido(calcular(elemento));
    // ResizeObserver también avisa al empezar a observar: da el valor inicial
    const observador = new ResizeObserver(actualizar);
    observador.observe(elemento);
    elemento.addEventListener("scroll", actualizar, { passive: true });

    return () => {
      observador.disconnect();
      elemento.removeEventListener("scroll", actualizar);
    };
  }, [ref]);

  return fundido;
}
