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
  /**
   * La primera diapositiva empieza en el centro y las siguientes se reparten a ambos lados (la 2.ª a la derecha, la
   * 3.ª a la izquierda, y así): las más cercanas a la primera quedan junto a ella. Sin esto, van en orden.
   */
  desdeElCentro?: boolean;
  /** Una diapositiva por hijo (cada uno con su key). */
  children: ReactNode;
}

/** Con dos o más diapositivas la lista se repite a cada lado: siempre hay diapositivas a ambos lados y se da la vuelta. */
const COPIAS = 3;
/** Tras soltar, cuánto se espera a que termine el desplazamiento para acomodar la del centro. */
const ESPERA_AJUSTE_MS = 140;
/** Puntos a la vista: con más diapositivas, los puntos se desplazan con la activa y los de los bordes se achican. */
const PUNTOS_VISIBLES = 7;

/** [1.ª, 2.ª, 3.ª, 4.ª, 5.ª] → [5.ª, 3.ª, 1.ª, 2.ª, 4.ª], y la posición de la 1.ª. */
function repartirDesdeElCentro<T>(lista: T[]): { orden: T[]; inicial: number } {
  const izquierda = lista.filter((_, indice) => indice > 0 && indice % 2 === 0).reverse();
  const derecha = lista.filter((_, indice) => indice % 2 === 1);
  return { orden: lista.length === 0 ? lista : [...izquierda, lista[0], ...derecha], inicial: izquierda.length };
}

/** Cuánto hay que desplazar la pista para que esa diapositiva quede al centro. */
function izquierdaPara(lista: HTMLElement, indice: number): number | null {
  const destino = lista.children[indice] as HTMLElement | undefined;
  return destino ? destino.offsetLeft - (lista.clientWidth - destino.offsetWidth) / 2 : null;
}

/**
 * Carrusel horizontal sin fin: la diapositiva del centro se resalta y las de los lados se ven más chicas y apagadas.
 * Se desliza con el dedo o el mouse, con las flechas, con los puntos o con el teclado, y al llegar a un extremo sigue
 * con las del otro. Tocar una de los lados la trae al centro (no abre lo que tiene adentro).
 */
export function Carrusel({ etiqueta, desdeElCentro = false, children }: Props) {
  const hijos = Children.toArray(children);
  const { orden: diapositivas, inicial } = desdeElCentro ? repartirDesdeElCentro(hijos) : { orden: hijos, inicial: 0 };
  const total = diapositivas.length;
  const enBucle = total > 1;
  // La copia del medio es la "real"; las de los costados solo acompañan y se salta a la del medio sin que se note
  const medio = enBucle ? total : 0;
  const llaves = diapositivas.map((diapositiva, indice) =>
    isValidElement(diapositiva) && diapositiva.key !== null ? String(diapositiva.key) : String(indice),
  );
  const orden = llaves.join("|");
  const copias = Array.from({ length: enBucle ? COPIAS : 1 }, (_, copia) => copia);

  const pista = useRef<HTMLUListElement>(null);
  const cuadro = useRef(0);
  const ajuste = useRef<number | undefined>(undefined);
  const [posicion, setPosicion] = useState(medio + inicial);
  const posicionActual = useRef(posicion);
  useEffect(() => {
    posicionActual.current = posicion;
  }, [posicion]);
  // Si cambia el orden (por ejemplo, las clínicas se reordenan al moverse), se vuelve a la inicial
  const [ordenMostrado, setOrdenMostrado] = useState(orden);
  if (ordenMostrado !== orden) {
    setOrdenMostrado(orden);
    setPosicion(medio + inicial);
  }
  const activa = total > 0 ? posicion % total : 0;
  const primerPunto = Math.min(Math.max(activa - Math.floor(PUNTOS_VISIBLES / 2), 0), Math.max(total - PUNTOS_VISIBLES, 0));
  const ultimoPunto = Math.min(primerPunto + PUNTOS_VISIBLES, total) - 1;

  const irA = useCallback((indice: number) => {
    const lista = pista.current;
    const izquierda = lista && izquierdaPara(lista, indice);
    if (!lista || izquierda === null || Math.abs(lista.scrollLeft - izquierda) < 2) return;
    const sinMovimiento = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    lista.scrollTo({ left: izquierda, behavior: sinMovimiento ? "auto" : "smooth" });
  }, []);

  /** Pone esa diapositiva al centro de golpe, sin animar su tamaño ni su brillo (para que el salto no se note). */
  const saltar = useCallback((indice: number) => {
    const lista = pista.current;
    const izquierda = lista && izquierdaPara(lista, indice);
    if (!lista || izquierda === null) return;
    lista.dataset.saltando = "";
    lista.scrollLeft = izquierda;
    setPosicion(indice);
    requestAnimationFrame(() => requestAnimationFrame(() => delete lista.dataset.saltando));
  }, []);

  // La activa es la que queda más cerca del centro mientras se desliza; al soltar, se acomoda al centro y, si quedó
  // en una de las copias, salta a la misma de la copia del medio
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
      setPosicion(cercana);
      ajuste.current = window.setTimeout(() => {
        const izquierda = izquierdaPara(lista, cercana);
        if (izquierda !== null && Math.abs(lista.scrollLeft - izquierda) >= 2) irA(cercana);
        else if (enBucle && (cercana < medio || cercana >= medio + total)) saltar(medio + (cercana % total));
      }, ESPERA_AJUSTE_MS);
    });
  };

  useEffect(
    () => () => {
      cancelAnimationFrame(cuadro.current);
      window.clearTimeout(ajuste.current);
    },
    [],
  );

  // Al aparecer o al cambiar el orden: la inicial al centro, sin animación
  useLayoutEffect(() => {
    saltar(medio + inicial);
  }, [orden, medio, inicial, saltar]);

  // Si cambia el ancho (girar el celular, redimensionar la ventana), la del centro sigue al centro
  useEffect(() => {
    const lista = pista.current;
    if (!lista || typeof ResizeObserver === "undefined") return;
    const observador = new ResizeObserver(() => saltar(posicionActual.current));
    observador.observe(lista);
    return () => observador.disconnect();
  }, [saltar]);

  function alPresionar(evento: KeyboardEvent<HTMLDivElement>) {
    if (!enBucle || (evento.key !== "ArrowRight" && evento.key !== "ArrowLeft")) return;
    evento.preventDefault();
    irA(posicion + (evento.key === "ArrowRight" ? 1 : -1));
  }

  return (
    <div className={estilos.carrusel} role="region" aria-roledescription="carrusel" aria-label={etiqueta} onKeyDown={alPresionar}>
      {enBucle && (
        <button
          type="button"
          className={`${estilos.flecha} ${estilos.anterior}`}
          onClick={() => irA(posicion - 1)}
          aria-label="Anterior"
        >
          <IconoChevron tamano={22} />
        </button>
      )}

      <ul ref={pista} className={estilos.pista} onScroll={alDesplazar}>
        {copias.map((copia) =>
          diapositivas.map((diapositiva, indice) => {
            const lugar = copia * total + indice;
            const esActiva = lugar === posicion;
            return (
              <li
                key={`${llaves[indice]}~${copia}`}
                className={`${estilos.diapositiva} ${esActiva ? estilos.activa : ""}`}
                aria-current={esActiva ? "true" : undefined}
                aria-label={`${indice + 1} de ${total}`}
                // Las copias repiten lo mismo: los lectores de pantalla solo leen la del medio
                aria-hidden={copia * total !== medio ? true : undefined}
                // Una de los lados: el primer toque la trae al centro
                onClickCapture={(evento) => {
                  if (esActiva) return;
                  evento.preventDefault();
                  evento.stopPropagation();
                  irA(lugar);
                }}
                onFocusCapture={() => {
                  if (!esActiva) irA(lugar);
                }}
              >
                {diapositiva}
              </li>
            );
          }),
        )}
      </ul>

      {enBucle && (
        <button
          type="button"
          className={`${estilos.flecha} ${estilos.siguiente}`}
          onClick={() => irA(posicion + 1)}
          aria-label="Siguiente"
        >
          <IconoChevron tamano={22} />
        </button>
      )}

      {enBucle && (
        <div className={estilos.puntos}>
          {diapositivas.slice(primerPunto, ultimoPunto + 1).map((_, posicionPunto) => {
            const indice = primerPunto + posicionPunto;
            // En el borde de la ventana, si hay más a ese lado: más chico, para que se note que siguen
            const enBorde = (indice === primerPunto && indice > 0) || (indice === ultimoPunto && indice < total - 1);
            return (
              <button
                key={llaves[indice]}
                type="button"
                className={`${estilos.punto} ${indice === activa ? estilos.puntoActivo : enBorde ? estilos.puntoBorde : ""}`}
                onClick={() => irA(posicion - activa + indice)}
                aria-label={`Ir a la ${indice + 1} de ${total}`}
                aria-current={indice === activa ? "true" : undefined}
              />
            );
          })}
        </div>
      )}
    </div>
  );
}
