import { useEffect, useState, type CSSProperties } from "react";
import { createPortal } from "react-dom";
import estilos from "./TransicionPixeles.module.css";

/** Cuánto tardan en aparecer (o irse) todos los cuadros, y lo que dura cada uno al crecer. */
const REPARTO_MS = 650;
const CUADRO_MS = 260;
/** Pantalla tapada del todo antes de empezar a destaparse. */
const PAUSA_MS = 140;

interface Cuadros {
  columnas: number;
  /** Retraso de cada cuadro al tapar y al destapar, al azar. */
  retrasos: { tapar: number; destapar: number }[];
}

/** Cuadrícula de cuadros que cubre la pantalla: 9 columnas en el celular, 16 en la computadora. */
function crearCuadros(): Cuadros {
  const columnas = window.innerWidth < 600 ? 9 : 16;
  const filas = Math.ceil(window.innerHeight / (window.innerWidth / columnas));
  const retrasos = Array.from({ length: columnas * filas }, () => ({
    tapar: Math.round(Math.random() * REPARTO_MS),
    destapar: Math.round(Math.random() * REPARTO_MS),
  }));
  return { columnas, retrasos };
}

interface Props {
  /** Pantalla tapada del todo: el momento de cambiar lo que hay debajo (por ejemplo, ir a otra página). */
  onCubierta?: () => void;
  /** Ya se destapó del todo. */
  onTerminar: () => void;
}

/**
 * Transición en pixeles: la pantalla se tapa con cuadros que aparecen al azar y luego se destapa de la misma forma.
 * Mientras dura, no deja hacer clic en la página.
 */
export function TransicionPixeles({ onCubierta, onTerminar }: Props) {
  const [cuadros] = useState(crearCuadros);
  const [fase, setFase] = useState<"tapar" | "destapar">("tapar");

  useEffect(() => {
    // Con menos movimiento pedido en el sistema, el cambio es inmediato
    const sinMovimiento = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const tramo = sinMovimiento ? 0 : REPARTO_MS + CUADRO_MS;
    const tapada = window.setTimeout(
      () => {
        onCubierta?.();
        setFase("destapar");
      },
      tramo + (sinMovimiento ? 0 : PAUSA_MS),
    );
    const fin = window.setTimeout(onTerminar, tramo * 2 + (sinMovimiento ? 0 : PAUSA_MS));
    return () => {
      window.clearTimeout(tapada);
      window.clearTimeout(fin);
    };
  }, [onCubierta, onTerminar]);

  return createPortal(
    <div
      className={`${estilos.capa} ${estilos[fase]}`}
      style={
        {
          "--columnas": cuadros.columnas,
          "--cuadro": `${CUADRO_MS}ms`,
        } as CSSProperties
      }
      aria-hidden="true"
    >
      {cuadros.retrasos.map((retraso, i) => (
        <span
          key={i}
          className={estilos.cuadro}
          style={
            {
              "--retraso": `${fase === "tapar" ? retraso.tapar : retraso.destapar}ms`,
            } as CSSProperties
          }
        />
      ))}
    </div>,
    document.body,
  );
}
