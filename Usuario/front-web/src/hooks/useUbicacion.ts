import { useContext } from "react";
import { UbicacionContexto, type ValorUbicacion } from "@/contexto/UbicacionContexto";

/** Ubicación del socio en tiempo real. Solo dentro del espacio del socio (LayoutSocio). */
export function useUbicacion(): ValorUbicacion {
  const valor = useContext(UbicacionContexto);
  if (!valor) {
    throw new Error("useUbicacion debe usarse dentro de <ProveedorUbicacion>");
  }
  return valor;
}
