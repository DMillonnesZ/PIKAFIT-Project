import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "./rutas";

/**
 * Sin sesión → al login, recordando a dónde quería ir (un enlace abierto sin sesión o una sesión vencida). Si la
 * cerró con el botón, no recuerda nada: quien entre después empieza en el inicio.
 */
export function RutaPrivada() {
  const { estado, sesionCerrada } = useSesion();
  const ubicacion = useLocation();

  if (estado !== "conectado") {
    return <Navigate to={RUTAS.acceso} replace state={sesionCerrada ? undefined : { desde: ubicacion.pathname }} />;
  }

  return <Outlet />;
}