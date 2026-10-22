import { Outlet } from "react-router-dom";
import { useSesion } from "@/hooks/useSesion";
import estilos from "./LayoutPanel.module.css";

/** Marco del panel: cabecera con la cuenta y el contenido de cada pantalla. */
export function LayoutPanel() {
  const { administrador, cerrarSesion } = useSesion();

  return (
    <div className={estilos.panel}>
      <header className={estilos.cabecera}>
        <span className={estilos.logo}>
          PIKA<span className={estilos.fit}>FIT</span>
        </span>
        <div className={estilos.cuenta}>
          <span>
            {administrador?.nombres} {administrador?.apellidos}
          </span>
          <button type="button" className={estilos.salir} onClick={() => void cerrarSesion()}>
            Cerrar sesión
          </button>
        </div>
      </header>
      <main className={estilos.contenido}>
        <Outlet />
      </main>
    </div>
  );
}