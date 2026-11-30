import { useState } from "react";
import { Link, Outlet } from "react-router-dom";
import { LogoPikafit } from "@/componentes/acceso/LogoPikafit";
import { IconoApagar } from "@/componentes/ui/Iconos";
import { ProveedorUbicacion } from "@/contexto/ProveedorUbicacion";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "@/rutas/rutas";
import estilos from "./LayoutSocio.module.css";

/** Marco del espacio del socio: barra superior (logo y apagar para cerrar sesión) y la ubicación en tiempo real. */
export function LayoutSocio() {
  const { cerrarSesion } = useSesion();
  const [saliendo, setSaliendo] = useState(false);

  async function salir() {
    setSaliendo(true);
    await cerrarSesion();
  }

  return (
    <ProveedorUbicacion>
      <div className={estilos.marco}>
        <header className={estilos.barra}>
          <div className={estilos.barraContenido}>
            <Link to={RUTAS.inicio} className={estilos.logo} aria-label="Ir al inicio">
              <LogoPikafit animado={false} tamano="barra" />
            </Link>
            <button
              type="button"
              className={estilos.salir}
              onClick={salir}
              disabled={saliendo}
              aria-label="Cerrar sesión"
              title="Cerrar sesión"
            >
              {saliendo ? (
                <span className={`${estilos.girando} anim-girar`} aria-hidden="true" />
              ) : (
                <IconoApagar tamano={20} />
              )}
            </button>
          </div>
        </header>
        <main className={estilos.contenido}>
          <Outlet />
        </main>
      </div>
    </ProveedorUbicacion>
  );
}
