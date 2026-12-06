import type { ComponentType } from "react";
import type { PropsIcono } from "@/componentes/ui/Iconos";
import { NumeroAnimado } from "@/componentes/ui/NumeroAnimado";
import estilos from "./EstadisticasClave.module.css";

export interface Estadistica {
  etiqueta: string;
  Icono: ComponentType<PropsIcono>;
  /** null: su módulo aún no existe. */
  valor: number | null;
}

/** Cuadrícula 2 × 2 de conteos con ícono amarillo. */
export function EstadisticasClave({ estadisticas, vacio }: { estadisticas: readonly Estadistica[]; vacio?: string }) {
  return (
    <>
      <ul className={estilos.cuadricula}>
        {estadisticas.map(({ etiqueta, Icono, valor }) => (
          <li key={etiqueta} className={estilos.estadistica}>
            <span className={estilos.icono}>
              <Icono tamano={26} />
            </span>
            <span>
              <strong className={valor === null ? estilos.valorVacio : estilos.valor}>
                {valor === null ? "—" : <NumeroAnimado valor={valor} />}
              </strong>
              <span className={estilos.etiqueta}>{etiqueta}</span>
            </span>
          </li>
        ))}
      </ul>
      {vacio && <p className={estilos.nota}>{vacio}</p>}
    </>
  );
}
