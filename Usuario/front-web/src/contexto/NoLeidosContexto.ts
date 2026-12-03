import { createContext } from "react";

export interface ValorNoLeidos {
  /** Comunicados publicados desde que abrió sus comunicados por última vez (lo cuenta el back). */
  cantidad: number;
  /** Abrió sus comunicados: el número vuelve a 0. */
  marcarVistos: () => Promise<void>;
}

export const NoLeidosContexto = createContext<ValorNoLeidos>({ cantidad: 0, marcarVistos: async () => {} });

/** Evento que avisa que llegaron comunicados (lo lanzan los avisos del sistema): se vuelve a contar al instante. */
export const EVENTO_COMUNICADOS_NUEVOS = "pikafit:comunicados-nuevos";
