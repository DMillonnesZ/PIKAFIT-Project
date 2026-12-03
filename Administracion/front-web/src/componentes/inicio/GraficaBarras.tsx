import { useId, useState, type CSSProperties } from "react";
import { useAncho } from "@/hooks/useAncho";
import { indicesEtiquetas, recortarEtiqueta, topeEje } from "@/utils/graficas";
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
  /** Alto de la gráfica en px. */
  alto?: number;
}

// Se dibuja a escala real (ancho medido del bloque): el texto y las barras no crecen con la pantalla
const MARGEN = { arriba: 28, derecha: 8, abajo: 28, izquierda: 36 }; // arriba: espacio para el total de la barra más alta
const DIVISIONES = 4;
const ANCHO_MAXIMO_BARRA = 64;
const SEPARACION_ETIQUETA = 10;
const ESPACIO_TOTAL = 34; // con columnas más angostas no se escribe el total encima
const ALTO_TOTAL = 18;

/**
 * Barras apiladas (SVG propio, sin librería). Cada columna tiene su riel de fondo; al cargar (y al cambiar los datos)
 * las barras crecen desde la base una tras otra y luego aparece el total encima. Al pasar el mouse por una barra
 * muestra sus valores; para lectores de pantalla va también una tabla oculta con los mismos datos.
 */
export function GraficaBarras({ etiquetas, series, vacio, alto = 220 }: Props) {
  const id = useId();
  const [referencia, ancho] = useAncho<HTMLDivElement>();
  const [activo, setActivo] = useState<number | null>(null);

  const totales = etiquetas.map((_, i) => series.reduce((suma, serie) => suma + (serie.valores[i] ?? 0), 0));
  const hayDatos = totales.some((total) => total > 0);
  const tope = topeEje(Math.max(0, ...totales), DIVISIONES);
  const areaAncho = Math.max(1, ancho - MARGEN.izquierda - MARGEN.derecha);
  const areaAlto = alto - MARGEN.arriba - MARGEN.abajo;
  const paso = areaAncho / Math.max(1, etiquetas.length);
  const anchoBarra = Math.max(3, Math.min(paso * 0.6, ANCHO_MAXIMO_BARRA));
  const y = (valor: number) => MARGEN.arriba + areaAlto - (valor / tope) * areaAlto;
  const centro = (i: number) => MARGEN.izquierda + paso * (i + 0.5);

  // Si cada barra tiene espacio, van todas las etiquetas (recortadas con "…"); si no, solo algunas repartidas
  const todas = paso >= 44;
  const visibles = new Set(
    todas ? etiquetas.map((_, i) => i) : indicesEtiquetas(etiquetas.length, Math.max(2, Math.floor(areaAncho / 64))),
  );
  const espacioEtiqueta = todas ? paso - SEPARACION_ETIQUETA : 64;
  const haciaIzquierda = activo !== null && centro(activo) > ancho * 0.6;
  const radio = Math.min(6, anchoBarra / 2);
  const conTotal = paso >= ESPACIO_TOTAL;
  // Si cambian los datos (otro rango), las barras vuelven a crecer
  const firma = `${etiquetas.join("|")}#${series.map((serie) => serie.valores.join(",")).join("#")}`;

  return (
    <div ref={referencia} className={estilos.contenedor}>
      <svg className={estilos.svg} width={ancho} height={alto} viewBox={`0 0 ${ancho} ${alto}`} role="img" aria-labelledby={`${id}-tabla`}>
        {Array.from({ length: DIVISIONES + 1 }, (_, i) => {
          const valor = (tope / DIVISIONES) * i;
          return (
            <g key={i}>
              <line className={estilos.cuadricula} x1={MARGEN.izquierda} x2={ancho - MARGEN.derecha} y1={y(valor)} y2={y(valor)} />
              <text className={estilos.eje} x={MARGEN.izquierda - 8} y={y(valor)} textAnchor="end" dominantBaseline="middle">
                {valor.toLocaleString("es-PE")}
              </text>
            </g>
          );
        })}

        {etiquetas.map((etiqueta, i) => {
          const x = centro(i) - anchoBarra / 2;
          let acumulado = 0;
          return (
            <g
              key={`${etiqueta}-${i}-${firma}`}
              className={activo !== null && activo !== i ? estilos.atenuada : undefined}
              onPointerEnter={() => setActivo(i)}
              onPointerLeave={() => setActivo(null)}
            >
              {/* Zona sensible de todo el alto, para que las barras bajas también muestren el globo */}
              <rect className={estilos.zona} x={MARGEN.izquierda + paso * i} y={MARGEN.arriba} width={paso} height={areaAlto} />
              {/* Riel: el alto completo de la columna, en sólido */}
              <rect className={estilos.riel} x={x} y={MARGEN.arriba} width={anchoBarra} height={areaAlto} rx={radio} />
              <g className={`${estilos.barra} anim-crecer-barra`} style={{ "--retraso": `${i * 45}ms` } as CSSProperties}>
                {series.map((serie) => {
                  const valor = serie.valores[i] ?? 0;
                  if (!valor) return null;
                  const arriba = y(acumulado + valor);
                  const altoBarra = y(acumulado) - arriba;
                  acumulado += valor;
                  return (
                    <rect key={serie.nombre} x={x} y={arriba} width={anchoBarra} height={Math.max(2, altoBarra - 1)} rx={radio} fill={serie.color} />
                  );
                })}
              </g>
              {conTotal && totales[i] > 0 && (
                <g className="anim-saltar" style={{ "--retraso": `${450 + i * 45}ms` } as CSSProperties} aria-hidden="true">
                  <rect
                    className={estilos.total}
                    x={centro(i) - (String(totales[i]).length * 7 + 14) / 2}
                    y={y(totales[i]) - ALTO_TOTAL - 5}
                    width={String(totales[i]).length * 7 + 14}
                    height={ALTO_TOTAL}
                    rx={ALTO_TOTAL / 2}
                  />
                  <text className={estilos.textoTotal} x={centro(i)} y={y(totales[i]) - 5 - ALTO_TOTAL / 2} textAnchor="middle" dominantBaseline="central">
                    {totales[i].toLocaleString("es-PE")}
                  </text>
                </g>
              )}
              {visibles.has(i) && (
                <text className={`${estilos.eje} ${activo === i ? estilos.ejeActivo : ""}`} x={centro(i)} y={alto - 8} textAnchor="middle">
                  <title>{etiqueta}</title>
                  {recortarEtiqueta(etiqueta, espacioEtiqueta)}
                </text>
              )}
            </g>
          );
        })}
      </svg>

      {!hayDatos && <p className={estilos.vacio}>{vacio}</p>}

      {hayDatos && activo !== null && (
        <div
          className={`${estilos.globo} ${haciaIzquierda ? estilos.globoIzquierda : ""}`}
          style={{ left: centro(activo) + (haciaIzquierda ? -anchoBarra / 2 : anchoBarra / 2) }}
          aria-hidden="true"
        >
          <p className={estilos.globoTitulo}>{etiquetas[activo]}</p>
          {series.map((serie) => (
            <p key={serie.nombre} className={estilos.globoFila}>
              <span className={estilos.punto} style={{ background: serie.color }} />
              {serie.nombre}: <strong>{(serie.valores[activo] ?? 0).toLocaleString("es-PE")}</strong>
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
                <tr key={`${etiqueta}-${i}`}>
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
