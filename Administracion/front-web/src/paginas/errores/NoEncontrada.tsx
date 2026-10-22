import { Link, useLocation } from "react-router-dom";
import { RUTAS } from "@/rutas/rutas";

/** Temporal: en el paso de errores usa la plantilla PaginaError con la mascota. */
export function NoEncontrada() {
  const { pathname } = useLocation();

  return (
    <main style={{ margin: "auto", padding: 24, display: "grid", gap: 12, textAlign: "center" }}>
      <h1>404</h1>
      <p>La dirección {pathname} no existe en el portal.</p>
      <Link to={RUTAS.inicio}>Ir al inicio</Link>
    </main>
  );
}