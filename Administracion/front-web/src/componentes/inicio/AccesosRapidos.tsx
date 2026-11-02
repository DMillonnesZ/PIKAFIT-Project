import type { ComponentType } from "react";
import { Link } from "react-router-dom";
import { IconoChevronDerecha, type PropsIcono } from "@/componentes/ui/Iconos";
import estilos from "./AccesosRapidos.module.css";

export interface Acceso {
  etiqueta: string;
  Icono: ComponentType<PropsIcono>;
  /** Sin ruta: el módulo aún no existe (atenuado, "Próximamente"). */
  ruta?: string;
}

/** Cuadrícula de atajos a los apartados del panel. */
export function AccesosRapidos({ accesos }: { accesos: readonly Acceso[] }) {
  return (
    <ul className={estilos.cuadricula}>
      {accesos.map(({ etiqueta, Icono, ruta }) => (
        <li key={etiqueta}>
          {ruta ? (
            <Link className={estilos.acceso} to={ruta}>
              <Icono tamano={28} />
              <span className={estilos.etiqueta}>{etiqueta}</span>
              <span className={estilos.flecha}>
                <IconoChevronDerecha tamano={14} />
              </span>
            </Link>
          ) : (
            <span className={`${estilos.acceso} ${estilos.pendiente}`} aria-disabled="true">
              <Icono tamano={28} />
              <span className={estilos.etiqueta}>{etiqueta}</span>
              <span className={estilos.proximamente}>Próximamente</span>
            </span>
          )}
        </li>
      ))}
    </ul>
  );
}
