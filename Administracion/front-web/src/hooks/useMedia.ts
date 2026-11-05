import { useSyncExternalStore } from "react";

/** true mientras la ventana cumpla la consulta CSS (ej. "(min-width: 1100px)"). */
export function useMedia(consulta: string): boolean {
  return useSyncExternalStore(
    (avisar) => {
      const lista = window.matchMedia(consulta);
      lista.addEventListener("change", avisar);
      return () => lista.removeEventListener("change", avisar);
    },
    () => window.matchMedia(consulta).matches,
    () => false,
  );
}
