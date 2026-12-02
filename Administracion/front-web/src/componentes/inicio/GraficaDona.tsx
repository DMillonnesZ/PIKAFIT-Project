import type { CSSProperties } from "react";
import { NumeroAnimado } from "@/componentes/ui/NumeroAnimado";
import estilos from "./GraficaDona.module.css";

export interface Segmento {
  etiqueta: string;
  valor: number;
  color: string;
}

interface Props {
  segmentos: readonly Segmento[];
  /** Texto bajo el porcentaje central; el porcentaje es el del primer segmento. */
  etiquetaCentro: string;
  /** Si se indica, la dona no tiene datos todavía: anillo gris, guiones y este texto. */
  vacio?: string;
}

const RADIO = 62;
const GROSOR = 18;
const CIRCUNFERENCIA = 2 * Math.PI * RADIO;
const SEPARACION = 3; // hueco entre segmentos, en unidades del trazo

/**
 * Dona (SVG propio) con el porcentaje del primer segmento al centro y la leyenda con los totales. Al cargar, cada
 * segmento se dibuja uno tras otro y el porcentaje sube hasta su valor.
 */
export function GraficaDona({ segmentos, etiquetaCentro, vacio }: Props) {
  const total = segmentos.reduce((suma, segmento) => suma + segmento.valor, 0);
  const sinDatos = vacio !== undefined;
  const hayDatos = !sinDatos && total > 0;
  const porcentaje = hayDatos ? Math.round((segmentos[0].valor / total) * 100) : null;

  let acumulado = 0;
  const arcos = hayDatos
    ? segmentos
        .filter((segmento) => segmento.valor > 0)
        .map((segmento) => {
          const largo = (segmento.valor / total) * CIRCUNFERENCIA;
          const arco = { ...segmento, largo, inicio: acumulado };
          acumulado += largo;
          return arco;
        })
    : [];
  const conHuecos = arcos.length > 1;
  // Si cambian los datos, los arcos se vuelven a dibujar
  const firma = arcos.map((arco) => arco.valor).join(",");

  return (
    <div className={estilos.dona}>
      <figure className={estilos.figura}>
        <svg viewBox="0 0 160 160" className={estilos.svg} aria-hidden="true">
          <circle cx="80" cy="80" r={RADIO} fill="none" stroke="var(--color-borde-suave)" strokeWidth={GROSOR} />
          {arcos.map((arco, i) => (
            <circle
              key={`${arco.etiqueta}-${firma}`}
              className="anim-trazar-arco"
              style={{ "--retraso": `${i * 180}ms` } as CSSProperties}
              cx="80"
              cy="80"
              r={RADIO}
              fill="none"
              stroke={arco.color}
              strokeWidth={GROSOR}
              strokeDasharray={`${Math.max(arco.largo - (conHuecos ? SEPARACION : 0), 0.5)} ${CIRCUNFERENCIA}`}
              strokeDashoffset={-arco.inicio}
              transform="rotate(-90 80 80)"
            />
          ))}
        </svg>
        <figcaption className={estilos.centro}>
          <strong className={estilos.porcentaje}>
            {porcentaje === null ? "—" : <NumeroAnimado valor={porcentaje} formato={(valor) => `${valor}%`} />}
          </strong>
          <span className={estilos.etiquetaCentro}>{etiquetaCentro}</span>
        </figcaption>
      </figure>

      <div className={estilos.lado}>
        <ul className={estilos.leyenda}>
          {segmentos.map((segmento) => (
            <li key={segmento.etiqueta}>
              <span className={estilos.punto} style={{ background: segmento.color }} />
              <span className={estilos.nombre} title={segmento.etiqueta}>
                {segmento.etiqueta}
              </span>
              <strong>{sinDatos ? "—" : segmento.valor}</strong>
            </li>
          ))}
        </ul>
        {sinDatos && <p className={estilos.vacio}>{vacio}</p>}
      </div>
    </div>
  );
}
