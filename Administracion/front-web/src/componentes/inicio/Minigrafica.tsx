import { useId } from "react";
import { trazoSuave, type Punto } from "@/utils/graficas";

const ANCHO = 96;
const ALTO = 40;

/** Línea pequeña amarilla con relleno degradado: la tendencia de una tarjeta de indicador. */
export function Minigrafica({ valores }: { valores: readonly number[] }) {
  const id = useId();
  if (valores.length < 2) return null;

  const minimo = Math.min(...valores);
  const rango = Math.max(...valores) - minimo || 1;
  const puntos: Punto[] = valores.map((valor, i) => [
    (i / (valores.length - 1)) * ANCHO,
    ALTO - 4 - ((valor - minimo) / rango) * (ALTO - 8),
  ]);
  const linea = trazoSuave(puntos, 2, ALTO - 2);

  return (
    <svg width={ANCHO} height={ALTO} viewBox={`0 0 ${ANCHO} ${ALTO}`} aria-hidden="true">
      <defs>
        <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="var(--color-primario)" stopOpacity="0.35" />
          <stop offset="100%" stopColor="var(--color-primario)" stopOpacity="0" />
        </linearGradient>
      </defs>
      {/* Al cargar, la línea se dibuja de izquierda a derecha con su relleno */}
      <path className="anim-revelar" d={`${linea} L${ANCHO},${ALTO} L0,${ALTO} Z`} fill={`url(#${id})`} />
      <path
        className="anim-trazar"
        pathLength={1}
        d={linea}
        fill="none"
        stroke="var(--color-primario)"
        strokeWidth="2"
        strokeLinecap="round"
      />
    </svg>
  );
}
