import { useContext } from "react";
import { SesionContexto, type ValorSesion } from "@/contexto/SesionContexto";

/** Acceso a la sesión desde cualquier componente que esté dentro de <ProveedorSesion>. */
export function useSesion(): ValorSesion {
  const valor = useContext(SesionContexto);
  if (!valor) {
    throw new Error("useSesion debe usarse dentro de <ProveedorSesion>");
  }
  return valor;
}