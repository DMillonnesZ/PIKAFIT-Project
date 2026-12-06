import { useId, useState, type CSSProperties, type PointerEvent } from "react";
import { useAncho } from "@/hooks/useAncho";
import { indicesEtiquetas, topeEje, trazoSuave, type Punto } from "@/utils/graficas";
import estilos from "./GraficaLineas.module.css";

export interface Serie {
  nombre: string;
  valores: readonly number[];
  /** primario: amarillo con relleno · gris: línea secundaria */
  tono: "primario" | "gris";
}

interface Props {
  etiquetas: readonly string[];
  series: readonly Serie[];
  /** Texto que se muestra sobre la cuadrícula cuando no hay datos. */
  vacio: string;
}

// Se dibuja a escala real (ancho medido del bloque): el texto no crece ni se encoge con la pantalla
const ALTO = 240;
const MARGEN = { arriba: 12, derecha: 16, abajo: 30, izquierda: 44 };
const AREA_ALTO = ALTO - MARGEN.arriba - MARGEN.abajo;
const DIVISIONES = 4;
const ESPACIO_POR_ETIQUETA = 56;
const COLORES = { primario: "var(--color-primario)", gris: "var(--color-texto-secundario)" };

/**
 * Variación del punto frente al anterior de la misma serie, en % con un decimal, siempre entre -100 y +100 (igual que
 * el back: la diferencia sobre el mayor de los dos). null si el anterior es 0 y no hay con qué comparar.
 */
function variacion(valores: readonly number[], i: number): number | null {
  const anterior = valores[i - 1];
  if (i < 1 || anterior === undefined || anterior === 0) return null;
  const actual = valores[i] ?? 0;
  return Math.round(((actual - anterior) / Math.max(actual, anterior)) * 1000) / 10;
}

/**
 * Gráfica de líneas suaves (SVG propio, sin librería). Al cargar (y al cambiar los datos) la línea se dibuja de
 * izquierda a derecha con su relleno y luego aparecen los puntos. Al pasar el mouse marca el punto más cercano con
 * una guía y muestra los valores y la variación frente al punto anterior. Para lectores de pantalla va también una
 * tabla oculta con los mismos datos.
 */
export function GraficaLineas({ etiquetas, series, vacio }: Props) {
  const id = useId();
  const [referencia, ancho] = useAncho<HTMLDivElement>();
  const areaAncho = Math.max(1, ancho - MARGEN.izquierda - MARGEN.derecha);
  const [activo, setActivo] = useState<number | null>(null);
  // Todo en cero también es "sin datos": una línea plana en el piso parece un error
  const hayDatos = etiquetas.length > 0 && series.some((serie) => serie.valores.some((valor) => valor > 0));

  const tope = topeEje(Math.max(0, ...series.flatMap((serie) => serie.valores)), DIVISIONES);
  const x = (i: number) => MARGEN.izquierda + (etiquetas.length > 1 ? (i / (etiquetas.length - 1)) * areaAncho : areaAncho / 2);
  const y = (valor: number) => MARGEN.arriba + AREA_ALTO - (valor / tope) * AREA_ALTO;
  const base = MARGEN.arriba + AREA_ALTO;

  function alMover(evento: PointerEvent<SVGRectElement>) {
    const caja = evento.currentTarget.ownerSVGElement?.getBoundingClientRect();
    if (!caja || etiquetas.length === 0) return;
    const posicion = ((evento.clientX - caja.left) / caja.width) * ancho;
    const relativo = (posicion - MARGEN.izquierda) / areaAncho;
    setActivo(Math.min(etiquetas.length - 1, Math.max(0, Math.round(relativo * (etiquetas.length - 1)))));
  }

  const conPuntos = etiquetas.length <= 12;
  const cantidadEtiquetas = Math.min(7, Math.max(2, Math.floor(areaAncho / ESPACIO_POR_ETIQUETA)));
  const visibles = new Set(indicesEtiquetas(etiquetas.length, cantidadEtiquetas));
  const valorMaximoActivo =
    activo === null ? 0 : Math.max(...series.map((serie) => serie.valores[activo] ?? 0));
  // Si cambian los datos (otro periodo), la gráfica se vuelve a dibujar
  const firma = `${etiquetas.join("|")}#${series.map((serie) => serie.valores.join(",")).join("#")}`;
  const cambio = activo === null || series.length === 0 ? null : variacion(series[0].valores, activo);

  return (
    <div ref={referencia} className={estilos.desplazable}>
      <div className={estilos.contenedor}>
        <svg className={estilos.svg} width={ancho} height={ALTO} viewBox={`0 0 ${ancho} ${ALTO}`} role="img" aria-labelledby={`${id}-tabla`}>
          <defs>
            <linearGradient id={`${id}-relleno`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="var(--color-primario)" stopOpacity="0.32" />
              <stop offset="100%" stopColor="var(--color-primario)" stopOpacity="0" />
            </linearGradient>
            <linearGradient id={`${id}-gris`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="var(--color-texto-secundario)" stopOpacity="0.18" />
              <stop offset="100%" stopColor="var(--color-texto-secundario)" stopOpacity="0" />
            </linearGradient>
          </defs>

          {/* Cuadrícula y eje Y */}
          {Array.from({ length: DIVISIONES + 1 }, (_, i) => {
            const valor = (tope / DIVISIONES) * i;
            return (
              <g key={i}>
                <line className={estilos.cuadricula} x1={MARGEN.izquierda} x2={ancho - MARGEN.derecha} y1={y(valor)} y2={y(valor)} />
                {hayDatos && (
                  <text className={estilos.eje} x={MARGEN.izquierda - 10} y={y(valor)} textAnchor="end" dominantBaseline="middle">
                    {valor.toLocaleString("es-PE", { maximumFractionDigits: 1 })}
                  </text>
                )}
              </g>
            );
          })}

          {hayDatos &&
            etiquetas.map((etiqueta, i) =>
              visibles.has(i) ? (
                <text key={i} className={estilos.eje} x={x(i)} y={ALTO - 8} textAnchor="middle">
                  {etiqueta}
                </text>
              ) : null,
            )}

          {hayDatos && activo !== null && (
            <line className={estilos.guia} x1={x(activo)} x2={x(activo)} y1={MARGEN.arriba} y2={base} />
          )}

          {hayDatos &&
            [...series].reverse().map((serie, orden) => {
              const puntos: Punto[] = serie.valores.map((valor, i) => [x(i), y(valor)]);
              const linea = trazoSuave(puntos, MARGEN.arriba, base);
              const ultimo = puntos[puntos.length - 1];
              const retraso = { "--retraso": `${orden * 120}ms` } as CSSProperties;
              return (
                <g key={`${serie.nombre}-${firma}`}>
                  <path
                    className="anim-revelar"
                    style={retraso}
                    d={`${linea} L${ultimo[0]},${base} L${puntos[0][0]},${base} Z`}
                    fill={`url(#${id}-${serie.tono === "primario" ? "relleno" : "gris"})`}
                  />
                  <path
                    className={`${estilos.linea} anim-trazar`}
                    style={retraso}
                    pathLength={1}
                    d={linea}
                    stroke={COLORES[serie.tono]}
                    strokeWidth={serie.tono === "primario" ? 3 : 2.25}
                  />
                  {puntos.map(([px, py], i) =>
                    conPuntos || i === activo ? (
                      <circle
                        key={i}
                        // Los puntos aparecen cuando la línea pasa por ellos; el del mouse, al instante
                        className={conPuntos ? "anim-saltar" : undefined}
                        style={
                          {
                            "--retraso": `${orden * 120 + 300 + (i / Math.max(1, puntos.length - 1)) * 600}ms`,
                          } as CSSProperties
                        }
                        cx={px}
                        cy={py}
                        r={i === activo ? 6 : 4.5}
                        fill={COLORES[serie.tono]}
                        stroke="var(--color-superficie)"
                        strokeWidth={i === activo ? 3 : 2}
                      />
                    ) : null,
                  )}
                </g>
              );
            })}

          {hayDatos && (
            <rect
              className={estilos.zonaPuntero}
              x={MARGEN.izquierda}
              y={MARGEN.arriba}
              width={areaAncho}
              height={AREA_ALTO}
              onPointerMove={alMover}
              onPointerLeave={() => setActivo(null)}
            />
          )}
        </svg>

        {!hayDatos && <p className={estilos.vacio}>{vacio}</p>}

        {hayDatos && activo !== null && (
          <div
            className={[
              estilos.globo,
              x(activo) > ancho * 0.6 ? estilos.globoIzquierda : "",
              // En la mitad baja el globo se abre hacia arriba, así nunca se sale del bloque
              y(valorMaximoActivo) > ALTO / 2 ? estilos.globoArriba : "",
            ].join(" ")}
            style={{ left: x(activo), top: y(valorMaximoActivo) }}
            aria-hidden="true"
          >
            <p className={estilos.globoCabecera}>
              <span className={estilos.globoTitulo}>{etiquetas[activo]}</span>
              {cambio !== null && (
                <span className={cambio >= 0 ? estilos.sube : estilos.baja}>
                  {cambio >= 0 ? "↗" : "↘"} {cambio > 0 ? "+" : ""}
                  {cambio.toLocaleString("es-PE")}%
                </span>
              )}
            </p>
            {series.map((serie) => (
              <p key={serie.nombre} className={estilos.globoFila}>
                <span className={estilos.cuadro} style={{ background: COLORES[serie.tono] }} />
                <span className={estilos.globoNombre}>{serie.nombre}</span>
                <strong>{(serie.valores[activo] ?? 0).toLocaleString("es-PE")}</strong>
              </p>
            ))}
            {cambio !== null && <p className={estilos.globoNota}>vs. {etiquetas[activo - 1]}</p>}
          </div>
        )}

        {/* Los mismos datos en texto, solo para lectores de pantalla */}
        <div className="solo-lectores">
          <table id={`${id}-tabla`}>
            <caption>{hayDatos ? series.map((serie) => serie.nombre).join(" y ") : vacio}</caption>
            {hayDatos && (
              <tbody>
                {etiquetas.map((etiqueta, i) => (
                  <tr key={i}>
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
    </div>
  );
}

/** Leyenda de colores de las series, para ponerla junto al título del bloque. */
export function LeyendaSeries({ series }: { series: readonly Pick<Serie, "nombre" | "tono">[] }) {
  return (
    <ul className={estilos.leyenda}>
      {series.map((serie) => (
        <li key={serie.nombre}>
          <span className={estilos.punto} style={{ background: COLORES[serie.tono] }} />
          {serie.nombre}
        </li>
      ))}
    </ul>
  );
}
