import { useId, type CSSProperties } from "react";
import { Link, useLocation } from "react-router-dom";
import { useNoLeidos } from "@/hooks/useNoLeidos";
import estilos from "./BarraNavegacion.module.css";
import { Insignia } from "./Insignia";
import { SECCIONES, seccionActual } from "./secciones";

/**
 * Centro del círculo de cada sección dentro del panel, en % del ancho (en el orden de SECCIONES). Los extremos dejan
 * sitio al hueco de la silueta sin tocar las esquinas redondeadas.
 */
const POSICIONES = [14.4, 28.64, 42.88, 57.12, 71.36, 85.6];
/** Alto del círculo dentro del panel (% del alto): la elegida sube al hueco y las demás quedan más abajo. */
const ALTO_ELEGIDA = 31;
const ALTO_RESTO = 42;

/*
 * Silueta del panel (960 × 325): borde de arriba recto con un hueco redondo bajo la sección elegida (x, en el ancho
 * del panel) y borde de abajo en curva. Al cambiar de sección el hueco se desliza (transición de "d").
 */
function silueta(x: number): string {
  return (
    `M0 56 Q0 40 22 40 L${x - 114} 40 Q${x - 90} 44 ${x - 89} 64 A96 96 0 1 0 ${x + 89} 64 ` +
    `Q${x + 90} 44 ${x + 114} 40 L938 40 Q960 40 960 56 C952 210 736 323 480 323 C224 323 8 210 0 56 Z`
  );
}

/**
 * Barra de secciones abajo al centro, en el celular (en la computadora van en la barra de arriba): siempre a la vista.
 * La sección actual sube al hueco como un círculo amarillo y, al elegir otra, el hueco y el círculo se mueven hasta ella.
 */
export function BarraNavegacion() {
  const id = useId();
  const { pathname } = useLocation();
  const elegida = seccionActual(pathname);
  const { cantidad } = useNoLeidos();
  const forma = silueta((POSICIONES[elegida] / 100) * 960);

  return (
    <nav className={estilos.barra} aria-label="Secciones">
      <svg className={estilos.panel} viewBox="0 0 960 325" aria-hidden="true">
        <defs>
          <linearGradient id={`${id}-fondo`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" className={estilos.fondoArriba} />
            <stop offset="1" className={estilos.fondoAbajo} />
          </linearGradient>
          <linearGradient id={`${id}-borde`} x1="0" y1="0" x2="0" y2="1">
            <stop offset="0" className={estilos.brillo} />
            <stop offset="0.45" className={estilos.brilloAbajo} />
          </linearGradient>
        </defs>
        <path
          d={forma}
          style={{ d: `path("${forma}")` } as CSSProperties}
          fill={`url(#${id}-fondo)`}
          stroke={`url(#${id}-borde)`}
          strokeWidth="3"
        />
      </svg>

      <ul className={estilos.lista}>
        {SECCIONES.map(({ ruta, nombre, Icono, conNoLeidos }, indice) => {
          const actual = indice === elegida;
          return (
            <li
              key={ruta}
              className={`${estilos.item} ${actual ? estilos.actual : ""}`}
              style={
                { "--x": `${POSICIONES[indice]}%`, "--y": `${actual ? ALTO_ELEGIDA : ALTO_RESTO}%` } as CSSProperties
              }
            >
              <Link to={ruta} className={estilos.enlace} aria-current={actual ? "page" : undefined}>
                <span className={estilos.circulo}>
                  <Icono tamano={actual ? 26 : 22} />
                  {conNoLeidos && !actual && <Insignia cantidad={cantidad} />}
                </span>
                <span className={estilos.nombre}>{nombre}</span>
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
