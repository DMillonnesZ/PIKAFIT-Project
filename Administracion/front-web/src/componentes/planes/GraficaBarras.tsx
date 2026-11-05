import { useId, useState } from "react";
import { indicesEtiquetas } from "@/utils/graficas";
import estilos from "./GraficaBarras.module.css";

export interface SerieBarras {
  nombre: string;
  valores: readonly number[];
  color: string;
}

interface Props {
  etiquetas: readonly string[];
  /** Se apilan en este orden, de abajo hacia arriba. */
  series: readonly SerieBarras[];
  vacio: string;
}

// Medidas internas del SVG (se escala al ancho del bloque)
const ANCHO = 300;
const ALTO = 150;
const MARGEN = { arriba: 8, derecha: 4, abajo: 20, izquierda: 20 };
const AREA_ANCHO = ANCHO - MARGEN.izquierda - MARGEN.derecha;
const AREA_ALTO = ALTO - MARGEN.arriba - MARGEN.abajo;
const DIVISIONES = 4;

/**
 * Barras apiladas por día (SVG propio, sin librería). Al pasar el mouse por una barra muestra sus valores; para
 * lectores de pantalla va también una tabla oculta con los mismos datos.
 */
export function GraficaBarras({ etiquetas, series, vacio }: Props) {
  const id = useId();
  const [activo, setActivo] = useState<number | null>(null);
  const totales = etiquetas.map((_, i) => series.reduce((suma, serie) => suma + (serie.valores[i] ?? 0), 0));
  const hayDatos = totales.some((total) => total > 0);
  // Son conteos: el tope es múltiplo de las divisiones para que las marcas del eje sean enteras
  const tope = Math.max(DIVISIONES, Math.ceil(Math.max(0, ...totales) / DIVISIONES) * DIVISIONES);
  const paso = AREA_ANCHO / Math.max(1, etiquetas.length);
  const ancho = Math.max(3, paso * 0.62);
  const y = (valor: number) => MARGEN.arriba + AREA_ALTO - (valor / tope) * AREA_ALTO;
  const visibles = new Set(indicesEtiquetas(etiquetas.length, 4));

  return (
    <div className={estilos.contenedor}>
      <svg className={estilos.svg} viewBox={`0 0 ${ANCHO} ${ALTO}`} role="img" aria-labelledby={`${id}-tabla`}>
        {Array.from({ length: DIVISIONES + 1 }, (_, i) => {
          const valor = (tope / DIVISIONES) * i;
          return (
            <g key={i}>
              <line className={estilos.cuadricula} x1={MARGEN.izquierda} x2={ANCHO - MARGEN.derecha} y1={y(valor)} y2={y(valor)} />
              <text className={estilos.eje} x={MARGEN.izquierda - 6} y={y(valor)} textAnchor="end" dominantBaseline="middle">
                {valor}
              </text>
            </g>
          );
        })}

        {etiquetas.map((etiqueta, i) => {
          const x = MARGEN.izquierda + paso * i + (paso - ancho) / 2;
          let acumulado = 0;
          return (
            <g
              key={etiqueta}
              className={activo !== null && activo !== i ? estilos.atenuada : undefined}
              onPointerEnter={() => setActivo(i)}
              onPointerLeave={() => setActivo(null)}
            >
              {/* Zona sensible de todo el alto, para que las barras bajas también muestren el globo */}
              <rect className={estilos.zona} x={MARGEN.izquierda + paso * i} y={MARGEN.arriba} width={paso} height={AREA_ALTO} />
              {series.map((serie) => {
                const valor = serie.valores[i] ?? 0;
                if (!valor) return null;
                const arriba = y(acumulado + valor);
                const alto = y(acumulado) - arriba;
                acumulado += valor;
                return <rect key={serie.nombre} x={x} y={arriba} width={ancho} height={Math.max(1, alto - 1)} rx={1.5} fill={serie.color} />;
              })}
              {visibles.has(i) && (
                <text className={estilos.eje} x={x + ancho / 2} y={ALTO - 6} textAnchor="middle">
                  {etiqueta}
                </text>
              )}
            </g>
          );
        })}
      </svg>

      {!hayDatos && <p className={estilos.vacio}>{vacio}</p>}

      {hayDatos && activo !== null && (
        <div
          className={`${estilos.globo} ${activo > etiquetas.length * 0.6 ? estilos.globoIzquierda : ""}`}
          style={{ left: `${((MARGEN.izquierda + paso * (activo + 0.5)) / ANCHO) * 100}%` }}
          aria-hidden="true"
        >
          <p className={estilos.globoTitulo}>{etiquetas[activo]}</p>
          {series.map((serie) => (
            <p key={serie.nombre} className={estilos.globoFila}>
              <span className={estilos.punto} style={{ background: serie.color }} />
              {serie.nombre}: <strong>{serie.valores[activo] ?? 0}</strong>
            </p>
          ))}
        </div>
      )}

      <div className="solo-lectores">
        <table id={`${id}-tabla`}>
          <caption>{hayDatos ? series.map((serie) => serie.nombre).join(", ") : vacio}</caption>
          {hayDatos && (
            <tbody>
              {etiquetas.map((etiqueta, i) => (
                <tr key={etiqueta}>
                  <th scope="row">{etiqueta}</th>
                  {series.map((serie) => (
                    <td key={serie.nombre}>
                      {serie.nombre}: {serie.valores[i] ?? 0}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          )}
        </table>
      </div>
    </div>
  );
}
