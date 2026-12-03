import { useContext } from "react";
import { NoLeidosContexto, type ValorNoLeidos } from "@/contexto/NoLeidosContexto";

/** El número de comunicados no leídos y cómo marcarlos como vistos (dentro de <ProveedorNoLeidos>). */
export function useNoLeidos(): ValorNoLeidos {
  return useContext(NoLeidosContexto);
}
