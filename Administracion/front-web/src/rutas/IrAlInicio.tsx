import { Navigate } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { inicioDe } from "./permisos";

/** "/": con sesión, al inicio de la zona de la cuenta; sin sesión, al login. */
export function IrAlInicio() {
  const { administrador } = useSesion();
  return <Navigate to={inicioDe(administrador)} replace />;
}
