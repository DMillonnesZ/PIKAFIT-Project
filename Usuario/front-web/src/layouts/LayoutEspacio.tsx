import { Outlet } from "react-router-dom";
import { BarraNavegacion } from "@/componentes/espacio/BarraNavegacion";
import estilos from "./LayoutEspacio.module.css";

/** Pantallas del espacio del socio: dejan libre el final de la página para la barra de secciones. */
export function LayoutEspacio() {
  return (
    <>
      <div className={estilos.contenido}>
        <Outlet />
      </div>
      <BarraNavegacion />
    </>
  );
}
