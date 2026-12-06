import { Outlet, useLocation } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { ErrorPantallaCompleta } from "@/paginas/errores/ErrorPantallaCompleta";
import { puedeVer } from "./permisos";

/**
 * Con sesión pero sin permiso para esta página (rol o alcance del menú) → página 403 a pantalla completa
 * (alguien escribió la URL a mano). Es solo para no mostrar una pantalla vacía: el back también responde 403.
 */
export function RutaPorRol() {
  const { administrador } = useSesion();
  const { pathname } = useLocation();

  if (!puedeVer(pathname, administrador)) {
    return <ErrorPantallaCompleta tipo="403" />;
  }

  return <Outlet />;
}
