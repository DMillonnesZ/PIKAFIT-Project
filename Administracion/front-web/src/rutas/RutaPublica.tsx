import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { inicioDe, puedeVer } from "./permisos";

/**
 * Con sesión → al inicio de su zona, o a la página que quería ver antes de iniciar sesión si esta cuenta puede verla.
 * Si la página la dejó otra cuenta (otro rol o zona), se va a su inicio en vez de mostrar "Acceso restringido".
 */
export function RutaPublica() {
  const { estado, administrador } = useSesion();
  const ubicacion = useLocation();

  if (estado === "conectado") {
    const desde = (ubicacion.state as { desde?: string } | null)?.desde;
    const destino = desde && puedeVer(desde, administrador) ? desde : inicioDe(administrador);
    return <Navigate to={destino} replace />;
  }

  return <Outlet />;
}
