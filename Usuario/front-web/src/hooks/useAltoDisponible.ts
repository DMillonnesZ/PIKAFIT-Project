import { useLayoutEffect, useRef, useState } from "react";

/**
 * Alto para que el elemento llegue justo al final de la pantalla sin que la página haga scroll: lo que queda debajo de
 * su borde superior, menos los rellenos de abajo de los contenedores (la barra de secciones en el celular). Se
 * recalcula al cambiar el tamaño de la ventana o al abrir el teclado del celular. Nunca baja de `minimo`.
 */
export function useAltoDisponible<T extends HTMLElement>(minimo: number) {
  const ref = useRef<T>(null);
  const [alto, setAlto] = useState<number>();

  useLayoutEffect(() => {
    function calcular() {
      const elemento = ref.current;
      if (!elemento) return;
      // offsetTop no cuenta las animaciones de entrada (transform), getBoundingClientRect sí
      let arriba = 0;
      for (let actual: HTMLElement | null = elemento; actual; actual = actual.offsetParent as HTMLElement | null) {
        arriba += actual.offsetTop;
      }
      let reserva = 0;
      for (let padre = elemento.parentElement; padre && padre !== document.body; padre = padre.parentElement) {
        const estilo = getComputedStyle(padre);
        reserva += parseFloat(estilo.paddingBottom) + parseFloat(estilo.borderBottomWidth);
      }
      const pantalla = window.visualViewport?.height ?? window.innerHeight;
      setAlto(Math.max(minimo, Math.floor(pantalla - arriba - reserva)));
    }

    calcular();
    window.addEventListener("resize", calcular);
    window.visualViewport?.addEventListener("resize", calcular);
    void document.fonts?.ready.then(calcular);
    return () => {
      window.removeEventListener("resize", calcular);
      window.visualViewport?.removeEventListener("resize", calcular);
    };
  }, [minimo]);

  return { ref, alto };
}
