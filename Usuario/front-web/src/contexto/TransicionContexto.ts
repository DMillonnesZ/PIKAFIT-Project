import { createContext } from "react";

export interface ValorTransicion {
  /** Tapa la pantalla en pixeles, cambia a la ruta con la pantalla tapada y la destapa. */
  irConPixeles: (ruta: string) => void;
  /** Hay una transición en curso (los botones que la inician se deshabilitan). */
  enCurso: boolean;
}

export const TransicionContexto = createContext<ValorTransicion | null>(null);
