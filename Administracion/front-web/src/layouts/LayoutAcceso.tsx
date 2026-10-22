import { Outlet } from "react-router-dom";
import estilos from "./LayoutAcceso.module.css";

/** Escenario del acceso. En el paso 8 recibe el gimnasio, la línea amarilla y la atleta. */
export function LayoutAcceso() {
  return (
    <main className={estilos.escenario}>
      <section className={estilos.tarjeta}>
        <Outlet />
      </section>
    </main>
  );
}