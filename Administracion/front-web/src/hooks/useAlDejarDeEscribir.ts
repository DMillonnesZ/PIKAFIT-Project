import { useEffect, useRef } from "react";

/** Pausa tras la última tecla antes de buscar: evita una consulta al back por cada letra. */
export const ESPERA_ESCRITURA_MS = 300;

/**
 * Búsqueda mientras se escribe (debounce): llama a aplicar con el texto sin espacios en los bordes cuando se deja de
 * escribir. Cada tecla reinicia la espera, así solo sale una consulta. aplicar debe ignorar el texto que ya está
 * aplicado (así no se repite la consulta ni se vuelve a la primera página). Enter puede aplicarlo al instante.
 */
export function useAlDejarDeEscribir(
  texto: string,
  aplicar: (texto: string) => void,
  espera: number = ESPERA_ESCRITURA_MS,
) {
  const ultimo = useRef(aplicar);
  useEffect(() => {
    ultimo.current = aplicar;
  });
  useEffect(() => {
    const limpio = texto.trim();
    const pausa = window.setTimeout(() => ultimo.current(limpio), espera);
    return () => window.clearTimeout(pausa);
  }, [texto, espera]);
}
