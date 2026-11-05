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
}

const ANCHO_MENU = 240;
const MARGEN = 8;

/**
 * Botón "…" con un menú de acciones. El menú se dibuja en el body (ninguna tabla con scroll lo recorta),
 * se abre hacia arriba si no cabe abajo y se cierra con Esc, al elegir, al pulsar fuera o al desplazar la página.
 */
export function MenuAcciones({ etiqueta, acciones }: Props) {
  const [abierto, setAbierto] = useState(false);
  const [posicion, setPosicion] = useState<CSSProperties>({});
  const boton = useRef<HTMLButtonElement>(null);
  const menu = useRef<HTMLUListElement>(null);
  const id = useId();

  // Junto al botón, alineado a su borde derecho
  useLayoutEffect(() => {
    if (!abierto || !boton.current || !menu.current) return;
    const caja = boton.current.getBoundingClientRect();
    const alto = menu.current.offsetHeight;
    const cabeAbajo = caja.bottom + MARGEN + alto <= window.innerHeight;
    setPosicion({
      top: cabeAbajo ? caja.bottom + 4 : Math.max(MARGEN, caja.top - 4 - alto),
      left: Math.max(MARGEN, Math.min(caja.right - ANCHO_MENU, window.innerWidth - ANCHO_MENU - MARGEN)),
    });
    menu.current.querySelector<HTMLButtonElement>("button:not(:disabled)")?.focus();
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
        cerrar();
        boton.current?.focus();
      }
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear);
    window.addEventListener("resize", cerrar);
    window.addEventListener("scroll", cerrar, true);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear);
      window.removeEventListener("resize", cerrar);
      window.removeEventListener("scroll", cerrar, true);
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
        onClick={() => setAbierto((valor) => !valor)}
      >
        <IconoPuntos />
      </button>
      {abierto &&
        createPortal(
          <ul ref={menu} id={id} role="menu" className={estilos.menu} style={{ ...posicion, width: ANCHO_MENU }}>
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
          document.body,
        )}
    </>
  );
}
