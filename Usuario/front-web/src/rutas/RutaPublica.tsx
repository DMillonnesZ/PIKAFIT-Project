import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { inicioDelSocio } from "@/utils/chequeo";

/**
 * Con sesión → a la página que quería ver antes de iniciar sesión, o a su espacio (directo a Rutina si ya tiene el
 * chequeo completo; si no, a las clínicas).
 */
export function RutaPublica() {
  const { estado, socio } = useSesion();
  const ubicacion = useLocation();

  if (estado === "conectado") {
    const desde = (ubicacion.state as { desde?: string } | null)?.desde;
    return <Navigate to={desde ?? inicioDelSocio(socio)} replace />;
  }

  return <Outlet />;
}
