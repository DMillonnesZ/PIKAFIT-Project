import { Navigate } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { inicioDelSocio } from "@/utils/chequeo";
import { RUTAS } from "./rutas";

/** "/": con sesión, a su espacio (o a las clínicas si le falta el chequeo); sin sesión, al login. */
export function IrAlInicio() {
  const { estado, socio } = useSesion();
  return <Navigate to={estado === "conectado" ? inicioDelSocio(socio) : RUTAS.acceso} replace />;
}
