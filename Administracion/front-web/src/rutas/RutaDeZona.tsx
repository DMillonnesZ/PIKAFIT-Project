import { Navigate, Outlet } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { inicioDe, zonaDe, type Zona } from "./permisos";

/**
 * Rutas de una zona (/panel del gimnasio o /clinica de las clínicas).
 * Una cuenta de la otra zona no ve un 403: vuelve a su propio inicio.
 */
export function RutaDeZona({ zona }: { zona: Zona }) {
  const { administrador } = useSesion();

  if (!administrador) return null;
  if (zonaDe(administrador) !== zona) {
    return <Navigate to={inicioDe(administrador)} replace />;
  }

  return <Outlet />;
}
