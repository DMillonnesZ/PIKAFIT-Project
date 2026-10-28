import { Outlet } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { PaginaError } from "@/paginas/errores/PaginaError";
import type { Rol } from "@/tipos/autenticacion";

interface Props {
  roles: readonly Rol[];
}

/**
 * Con sesión pero sin el rol → página 403 (alguien escribió la URL a mano).
 * Es solo para no mostrar una pantalla vacía: la seguridad real está en el back, que responde 403.
 */
export function RutaPorRol({ roles }: Props) {
  const { administrador } = useSesion();

  if (!administrador || !roles.includes(administrador.rol)) {
    return <PaginaError tipo="403" />;
  }

  return <Outlet />;
}
