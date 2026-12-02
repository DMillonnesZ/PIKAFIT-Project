import { useEffect, useId, useLayoutEffect, useRef, useState, type CSSProperties } from "react";
import { createPortal } from "react-dom";
import { IconoPuntos } from "./Iconos";
import estilos from "./MenuAcciones.module.css";

export interface AccionMenu {
  etiqueta: string;
  onElegir: () => void;
  /** Rojo: acción que no se deshace. */
  peligro?: boolean;
  /** Deshabilitada con su motivo (se ve como texto debajo). */
  motivo?: string;
}

interface Props {
  /** Texto para el lector de pantalla: "Acciones de PikaFit Surco". */
  etiqueta: string;
  acciones: readonly AccionMenu[];
  /** Mientras se procesa otra acción. */
  deshabilitado?: boolean;
}

const MARGEN = 8;

/**
 * Botón "⋮" con un menú de acciones (las de peligro van al final, separadas por una línea). El menú se dibuja en el
 * body, o dentro del panel o ventana que lo contiene (ninguna tabla con scroll lo recorta y queda sobre el panel); se
 * abre hacia arriba si no cabe abajo y se cierra con Esc, al elegir, al pulsar fuera o al desplazar la página.
 */
export function MenuAcciones({ etiqueta, acciones, deshabilitado = false }: Props) {
  const [abierto, setAbierto] = useState(false);
  const [posicion, setPosicion] = useState<CSSProperties>({});
  const [contenedor, setContenedor] = useState<HTMLElement>(document.body);
  const boton = useRef<HTMLButtonElement>(null);
  const menu = useRef<HTMLUListElement>(null);
  const id = useId();

  // Junto al botón, alineado a su borde derecho
  useLayoutEffect(() => {
    if (!abierto || !boton.current || !menu.current) return;
    const caja = boton.current.getBoundingClientRect();
    const alto = menu.current.offsetHeight;
    const ancho = menu.current.offsetWidth;
    const cabeAbajo = caja.bottom + MARGEN + alto <= window.innerHeight;
    const top = cabeAbajo ? caja.bottom + 4 : Math.max(MARGEN, caja.top - 4 - alto);
    const left = Math.max(MARGEN, Math.min(caja.right - ancho, window.innerWidth - ancho - MARGEN));
    // Dentro de un panel con animación, "fixed" se mide desde el panel: se corrige la diferencia
    // (sin la animación de entrada, que lo desplaza unos píxeles mientras corre)
    menu.current.style.animation = "none";
    menu.current.style.top = `${top}px`;
    menu.current.style.left = `${left}px`;
    const real = menu.current.getBoundingClientRect();
    menu.current.style.animation = "";
    setPosicion({ top: 2 * top - real.top, left: 2 * left - real.left });
    menu.current.querySelector<HTMLButtonElement>("button:not(:disabled)")?.focus({ preventScroll: true });
  }, [abierto]);

  useEffect(() => {
    if (!abierto) return;
    const cerrar = () => setAbierto(false);
    const alPulsar = (evento: PointerEvent) => {
      const objetivo = evento.target as Node;
      if (!menu.current?.contains(objetivo) && !boton.current?.contains(objetivo)) cerrar();
    };
    const alTeclear = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") {
        // Solo cierra el menú, no el panel que lo contiene
        evento.preventDefault();
        evento.stopPropagation();
        cerrar();
        boton.current?.focus();
      }
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear, true);
    window.addEventListener("resize", cerrar);
    // Desplazar la página lo cierra (quedaría flotando fuera de lugar); desplazar dentro de la lista, no
    const alDesplazar = (evento: Event) => {
      if (!menu.current?.contains(evento.target as Node)) cerrar();
    };
    window.addEventListener("scroll", alDesplazar, true);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear, true);
      window.removeEventListener("resize", cerrar);
      window.removeEventListener("scroll", alDesplazar, true);
    };
  }, [abierto]);

  return (
    <>
      <button
        ref={boton}
        type="button"
        className={`${estilos.boton} ${abierto ? estilos.activo : ""}`}
        aria-label={etiqueta}
        aria-haspopup="menu"
        aria-expanded={abierto}
        aria-controls={abierto ? id : undefined}
        disabled={deshabilitado}
        onClick={() => {
          setContenedor(boton.current?.closest("dialog") ?? document.body);
          setAbierto((valor) => !valor);
        }}
      >
        <IconoPuntos />
      </button>
      {abierto &&
        createPortal(
          <ul ref={menu} id={id} role="menu" className={estilos.menu} style={posicion}>
            {acciones.map((accion) => (
              <li key={accion.etiqueta} role="none">
                <button
                  type="button"
                  role="menuitem"
                  className={`${estilos.opcion} ${accion.peligro ? estilos.peligro : ""}`}
                  disabled={accion.motivo !== undefined}
                  onClick={() => {
                    setAbierto(false);
                    accion.onElegir();
                  }}
                >
                  {accion.etiqueta}
                  {accion.motivo && <small>{accion.motivo}</small>}
                </button>
              </li>
            ))}
          </ul>,
          contenedor,
        )}
    </>
  );
}
