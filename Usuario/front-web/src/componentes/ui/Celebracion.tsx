import { useEffect, type CSSProperties } from "react";
import { createPortal } from "react-dom";
import { IconoCheck } from "./Iconos";
import estilos from "./Celebracion.module.css";

/** Cuánto se queda la insignia en pantalla. */
const DURACION_MS = 3_800;
const COLORES = 5;

/** Piezas de confeti: dirección, distancia, giro y color al azar (se calculan una vez al cargar la app). */
const PIEZAS = Array.from({ length: 36 }, (_, i) => {
  const angulo = (i / 36) * Math.PI * 2 + Math.random() * 0.4;
  const distancia = 90 + Math.random() * 130;
  return {
    x: Math.round(Math.cos(angulo) * distancia * 1.6),
    y: Math.round(Math.sin(angulo) * distancia - 40),
    giro: Math.round(Math.random() * 720 - 360),
    retraso: Math.round(Math.random() * 120),
    color: (i % COLORES) + 1,
    redonda: i % 3 === 0,
  };
});

interface Props {
  titulo: string;
  detalle?: string;
  /** Se llama cuando la insignia termina de mostrarse (o el socio la cierra). */
  onTerminar: () => void;
}

/** Insignia flotante con una lluvia de confeti para celebrar un logro ("¡Atención solicitada!"). */
export function Celebracion({ titulo, detalle, onTerminar }: Props) {
  useEffect(() => {
    const reloj = window.setTimeout(onTerminar, DURACION_MS);
    return () => window.clearTimeout(reloj);
  }, [onTerminar]);

  return createPortal(
    <div className={estilos.capa} role="status" aria-live="polite">
      <div className={estilos.centro}>
        {PIEZAS.map((pieza, i) => (
          <span
            key={i}
            aria-hidden="true"
            className={`${estilos.pieza} ${pieza.redonda ? estilos.redonda : ""}`}
            style={
              {
                "--x": `${pieza.x}px`,
                "--y": `${pieza.y}px`,
                "--giro": `${pieza.giro}deg`,
                "--retraso": `${pieza.retraso}ms`,
                "--color": `var(--color-confeti-${pieza.color})`,
              } as CSSProperties
            }
          />
        ))}
        <button type="button" className={estilos.insignia} onClick={onTerminar} aria-label={`${titulo}. Cerrar`}>
          <span className={estilos.check} aria-hidden="true">
            <IconoCheck tamano={20} />
          </span>
          <span className={estilos.textos}>
            <strong>{titulo}</strong>
            {detalle && <small>{detalle}</small>}
          </span>
        </button>
      </div>
    </div>,
    document.body,
  );
}
