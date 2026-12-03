import { Link, useLocation } from "react-router-dom";
import { IconoChevron } from "@/componentes/ui/Iconos";
import { useNoLeidos } from "@/hooks/useNoLeidos";
import estilos from "./MenuSecciones.module.css";
import { Insignia } from "./Insignia";
import { SECCIONES, seccionActual } from "./secciones";

/**
 * Secciones en la barra de arriba, en la computadora (en el celular van abajo). Cada una muestra su ícono; la elegida
 * se abre con su nombre entre flechas amarillas.
 */
export function MenuSecciones() {
  const { pathname } = useLocation();
  const elegida = seccionActual(pathname);
  const { cantidad } = useNoLeidos();

  return (
    <nav className={estilos.menu} aria-label="Secciones">
      <ul className={estilos.lista}>
        {SECCIONES.map(({ ruta, nombre, Icono, conNoLeidos }, indice) => {
          const actual = indice === elegida;
          return (
            <li key={ruta}>
              <Link
                to={ruta}
                className={`${estilos.enlace} ${actual ? estilos.actual : ""}`}
                aria-current={actual ? "page" : undefined}
                title={nombre}
              >
                <span className={`${estilos.flecha} ${estilos.flechaIzquierda}`} aria-hidden="true">
                  <IconoChevron tamano={20} />
                </span>
                <span className={estilos.icono}>
                  <Icono tamano={19} />
                  {conNoLeidos && !actual && <Insignia cantidad={cantidad} />}
                </span>
                <span className={estilos.nombre}>{nombre}</span>
                <span className={estilos.flecha} aria-hidden="true">
                  <IconoChevron tamano={20} />
                </span>
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
