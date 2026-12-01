import { useEffect, useId, useRef } from "react";
import { createPortal } from "react-dom";
import { Boton } from "./Boton";
import estilos from "./RayoPartido.module.css";

/** Rayo vertical en zigzag: cae y se parte por la mitad. */
const FORMA = "M74 0 L16 150 L58 150 L34 280 L112 112 L68 112 L98 0 Z";

interface Props {
  titulo: string;
  mensaje: string;
  onCerrar: () => void;
}

/**
 * Aviso del rayo partido: un rayo cae brillando, choca y se parte en dos mitades que se abren hacia los lados; de la
 * grieta sale la tarjeta con el mensaje. Escape, "Entendido" o tocar fuera lo cierran.
 */
export function RayoPartido({ titulo, mensaje, onCerrar }: Props) {
  const id = useId();
  const entendido = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    entendido.current?.focus({ preventScroll: true });
    const alPresionar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") onCerrar();
    };
    document.addEventListener("keydown", alPresionar);
    return () => document.removeEventListener("keydown", alPresionar);
  }, [onCerrar]);

  return createPortal(
    <div className={estilos.capa} onClick={onCerrar}>
      <div className={estilos.escena}>
        <span className={estilos.destello} aria-hidden="true" />
        <div className={estilos.rayo} aria-hidden="true">
          {(["izquierda", "derecha"] as const).map((lado) => (
            <svg key={lado} className={`${estilos.mitad} ${estilos[lado]}`} viewBox="0 0 128 280">
              <path d={FORMA} />
            </svg>
          ))}
        </div>

        <div
          className={estilos.tarjeta}
          role="alertdialog"
          aria-modal="true"
          aria-labelledby={`${id}-titulo`}
          aria-describedby={`${id}-mensaje`}
          onClick={(evento) => evento.stopPropagation()}
        >
          <strong id={`${id}-titulo`} className={estilos.titulo}>
            {titulo}
          </strong>
          <p id={`${id}-mensaje`}>{mensaje}</p>
          <Boton ref={entendido} tamano="compacto" onClick={onCerrar}>
            Entendido
          </Boton>
        </div>
      </div>
    </div>,
    document.body,
  );
}
