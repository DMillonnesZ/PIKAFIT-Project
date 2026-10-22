import { Outlet } from "react-router-dom";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useSesion } from "@/hooks/useSesion";

/** Antes de mostrar cualquier pantalla, espera a saber si hay sesión. */
export function Raiz() {
  const { estado, error, reintentar } = useSesion();

  if (estado === "verificando") {
    return <PantallaCarga mensaje="Recuperando tu sesión…" />;
  }

  // Temporal: en el paso de errores se reemplaza por la página de error con la mascota
  if (estado === "error") {
    return (
      <main role="alert" style={{ margin: "auto", padding: 24, display: "grid", gap: 12, textAlign: "center" }}>
        <p>{error?.message}</p>
        <button type="button" onClick={reintentar}>
          Reintentar
        </button>
      </main>
    );
  }

  return <Outlet />;
}