import { createPortal } from "react-dom";
import { Outlet } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import { PaginaError } from "@/paginas/errores/PaginaError";
import type { Rol } from "@/tipos/autenticacion";
import estilos from "./RutaPorRol.module.css";

interface Props {
  roles: readonly Rol[];
}

/**
 * Con sesión pero sin el rol → página 403 (alguien escribió la URL a mano).
 * Se muestra a pantalla completa, por encima del panel (barra lateral incluida), igual que el resto de errores.
 * Es solo para no mostrar una pantalla vacía: la seguridad real está en el back, que responde 403.
 */
export function RutaPorRol({ roles }: Props) {
  const { administrador } = useSesion();

  if (!administrador || !roles.includes(administrador.rol)) {
    return createPortal(
      <div className={estilos.pantallaCompleta}>
        <PaginaError tipo="403" />
      </div>,
      document.body,
    );
  }

  return <Outlet />;
}
