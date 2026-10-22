import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "./rutas";

/** Sin sesión → al login, recordando a dónde quería ir. */
export function RutaPrivada() {
  const { estado } = useSesion();
  const ubicacion = useLocation();

  if (estado !== "conectado") {
    return <Navigate to={RUTAS.acceso} replace state={{ desde: ubicacion.pathname }} />;
  }

  return <Outlet />;
}