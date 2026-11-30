import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "./rutas";

/** Con sesión → a la página que quería ver antes de iniciar sesión, o a su espacio. */
export function RutaPublica() {
  const { estado } = useSesion();
  const ubicacion = useLocation();

  if (estado === "conectado") {
    const desde = (ubicacion.state as { desde?: string } | null)?.desde;
    return <Navigate to={desde ?? RUTAS.inicio} replace />;
  }

  return <Outlet />;
}
