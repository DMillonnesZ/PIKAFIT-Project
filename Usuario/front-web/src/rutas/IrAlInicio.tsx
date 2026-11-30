import { Navigate } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "./rutas";

/** "/": con sesión, a su espacio; sin sesión, al login. */
export function IrAlInicio() {
  const { estado } = useSesion();
  return <Navigate to={estado === "conectado" ? RUTAS.inicio : RUTAS.acceso} replace />;
}
