import { useContext } from "react";
import { TransicionContexto, type ValorTransicion } from "@/contexto/TransicionContexto";

/** Transición en pixeles desde cualquier pantalla dentro de <ProveedorTransicion>. */
export function useTransicion(): ValorTransicion {
  const valor = useContext(TransicionContexto);
  if (!valor) {
    throw new Error("useTransicion debe usarse dentro de <ProveedorTransicion>");
  }
  return valor;
}
