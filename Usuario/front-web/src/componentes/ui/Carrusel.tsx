import {
  Children,
  isValidElement,
  useCallback,
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
  type KeyboardEvent,
  type ReactNode,
} from "react";
import { IconoChevron } from "./Iconos";
import estilos from "./Carrusel.module.css";

interface Props {
  /** Nombre del carrusel para los lectores de pantalla ("Clínicas afiliadas"). */
  etiqueta: string;
  /** Una diapositiva por hijo (cada uno con su key). */
  children: ReactNode;
}

/**
 * Carrusel horizontal: la diapositiva del centro se resalta y las de los lados se ven más chicas y apagadas. Se
 * desliza con el dedo o el mouse, con las flechas, con los puntos o con el teclado. Tocar una de los lados la trae
 * al centro (no abre lo que tiene adentro).
 */
export function Carrusel({ etiqueta, children }: Props) {
  const diapositivas = Children.toArray(children);
  const total = diapositivas.length;
  const pista = useRef<HTMLUListElement>(null);
  const cuadro = useRef(0);
  const ajuste = useRef<number | undefined>(undefined);
  const [elegida, setElegida] = useState(0);
  const activa = Math.min(elegida, Math.max(0, total - 1));

  const irA = useCallback((indice: number) => {
    const lista = pista.current;
    const destino = lista?.children[indice] as HTMLElement | undefined;
    if (!lista || !destino) return;
    const izquierda = destino.offsetLeft - (lista.clientWidth - destino.offsetWidth) / 2;
    if (Math.abs(lista.scrollLeft - izquierda) < 2) return;
    const sinMovimiento = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    lista.scrollTo({ left: izquierda, behavior: sinMovimiento ? "auto" : "smooth" });
  }, []);

  // La activa es la que queda más cerca del centro mientras se desliza; al soltar, se acomoda al centro
  const alDesplazar = () => {
    cancelAnimationFrame(cuadro.current);
    window.clearTimeout(ajuste.current);
    cuadro.current = requestAnimationFrame(() => {
      const lista = pista.current;
      if (!lista) return;
      const centro = lista.scrollLeft + lista.clientWidth / 2;
      let cercana = 0;
      let menor = Number.POSITIVE_INFINITY;
      Array.from(lista.children).forEach((hijo, indice) => {
        const elemento = hijo as HTMLElement;
        const distancia = Math.abs(elemento.offsetLeft + elemento.offsetWidth / 2 - centro);
        if (distancia < menor) {
          menor = distancia;
          cercana = indice;
        }
      });
      setElegida(cercana);
      ajuste.current = window.setTimeout(() => irA(cercana), 140);
    });
  };

  useEffect(
    () => () => {
      cancelAnimationFrame(cuadro.current);
      window.clearTimeout(ajuste.current);
    },
    [],
  );

  // Si cambia el orden (por ejemplo, las clínicas se reordenan al moverse), se vuelve a la primera
  const orden = diapositivas.map((diapositiva, indice) => (isValidElement(diapositiva) ? diapositiva.key : indice)).join("|");
  useLayoutEffect(() => {
    pista.current?.scrollTo({ left: 0, behavior: "auto" });
  }, [orden]);

  function alPresionar(evento: KeyboardEvent<HTMLDivElement>) {
    if (evento.key === "ArrowRight" && activa < total - 1) {
      evento.preventDefault();
      irA(activa + 1);
    } else if (evento.key === "ArrowLeft" && activa > 0) {
      evento.preventDefault();
      irA(activa - 1);
    }
  }

  return (
    <div className={estilos.carrusel} role="region" aria-roledescription="carrusel" aria-label={etiqueta} onKeyDown={alPresionar}>
      {total > 1 && (
        <button
          type="button"
          className={`${estilos.flecha} ${estilos.anterior}`}
          onClick={() => irA(activa - 1)}
          disabled={activa === 0}
          aria-label="Anterior"
        >
          <IconoChevron tamano={22} />
        </button>
      )}

      <ul ref={pista} className={estilos.pista} onScroll={alDesplazar}>
        {diapositivas.map((diapositiva, indice) => (
          <li
            key={isValidElement(diapositiva) && diapositiva.key !== null ? diapositiva.key : indice}
            className={`${estilos.diapositiva} ${indice === activa ? estilos.activa : ""}`}
            aria-current={indice === activa ? "true" : undefined}
            aria-label={`${indice + 1} de ${total}`}
            // Una de los lados: el primer toque la trae al centro
            onClickCapture={(evento) => {
              if (indice === activa) return;
              evento.preventDefault();
              evento.stopPropagation();
              irA(indice);
            }}
            onFocusCapture={() => {
              if (indice !== activa) irA(indice);
            }}
          >
            {diapositiva}
          </li>
        ))}
      </ul>

      {total > 1 && (
        <button
          type="button"
          className={`${estilos.flecha} ${estilos.siguiente}`}
          onClick={() => irA(activa + 1)}
          disabled={activa === total - 1}
          aria-label="Siguiente"
        >
          <IconoChevron tamano={22} />
        </button>
      )}

      {total > 1 && (
        <div className={estilos.puntos}>
          {diapositivas.map((_, indice) => (
            <button
              key={indice}
              type="button"
              className={`${estilos.punto} ${indice === activa ? estilos.puntoActivo : ""}`}
              onClick={() => irA(indice)}
              aria-label={`Ir a la ${indice + 1} de ${total}`}
              aria-current={indice === activa ? "true" : undefined}
            />
          ))}
        </div>
      )}
    </div>
  );
}
