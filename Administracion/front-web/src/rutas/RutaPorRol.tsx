import { Outlet } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { ErrorPantallaCompleta } from "@/paginas/errores/ErrorPantallaCompleta";
import type { Rol } from "@/tipos/autenticacion";
import { esGeneral } from "@/utils/alcance";

interface Props {
  roles: readonly Rol[];
  /** true: además del rol, solo la administración general (un administrador de sede ve el 403). */
  soloGeneral?: boolean;
}

/**
 * Con sesión pero sin el rol (o sin el alcance) → página 403 a pantalla completa (alguien escribió la URL a mano).
 * Es solo para no mostrar una pantalla vacía: la seguridad real está en el back, que responde 403.
 */
export function RutaPorRol({ roles, soloGeneral = false }: Props) {
  const { administrador } = useSesion();

  if (!administrador || !roles.includes(administrador.rol) || (soloGeneral && !esGeneral(administrador))) {
    return <ErrorPantallaCompleta tipo="403" />;
  }

  return <Outlet />;
}
