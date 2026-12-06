import { useState } from "react";
import { Link, Outlet, useLocation } from "react-router-dom";
import { LogoPikafit } from "@/componentes/acceso/LogoPikafit";
import { MenuSecciones } from "@/componentes/espacio/MenuSecciones";
import { IconoApagar } from "@/componentes/ui/Iconos";
import { ProveedorNoLeidos } from "@/contexto/ProveedorNoLeidos";
import { ProveedorTransicion } from "@/contexto/ProveedorTransicion";
import { ProveedorUbicacion } from "@/contexto/ProveedorUbicacion";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS, RUTAS_ESPACIO } from "@/rutas/rutas";
import estilos from "./LayoutSocio.module.css";

/**
 * Marco del espacio del socio: barra superior (logo y apagar para cerrar sesión), la ubicación en tiempo real y la
 * transición en pixeles entre pantallas. Los comunicados están en la barra de secciones de abajo.
 */
export function LayoutSocio() {
  const { cerrarSesion } = useSesion();
  const [saliendo, setSaliendo] = useState(false);
  const { pathname } = useLocation();
  const enEspacio = RUTAS_ESPACIO.some((ruta) => pathname.startsWith(ruta));

  async function salir() {
    setSaliendo(true);
    await cerrarSesion();
  }

  return (
    <ProveedorUbicacion>
      <ProveedorTransicion>
        <ProveedorNoLeidos>
          <div className={estilos.marco}>
            <header className={`${estilos.barra} ${enEspacio ? estilos.barraEspacio : ""}`}>
              <div className={estilos.barraContenido}>
                <Link to={enEspacio ? RUTAS.rutina : RUTAS.inicio} className={estilos.logo} aria-label="Ir al inicio">
                  <LogoPikafit animado={false} tamano="barra" />
                </Link>
                {enEspacio && <MenuSecciones />}
                <div className={estilos.acciones}>
                  <button
                    type="button"
                    className={`${estilos.circulo} ${estilos.salir}`}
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
              </div>
            </header>
            <main className={estilos.contenido}>
              <Outlet />
            </main>
          </div>
        </ProveedorNoLeidos>
      </ProveedorTransicion>
    </ProveedorUbicacion>
  );
}
