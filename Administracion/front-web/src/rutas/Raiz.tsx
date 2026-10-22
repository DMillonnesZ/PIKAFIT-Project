import { useCallback, useState, type ReactNode } from "react";
import { Outlet } from "react-router-dom";
import { IntroRayo } from "@/componentes/acceso/IntroRayo";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useSesion } from "@/hooks/useSesion";
import { introYaVista } from "@/utils/intro";

type EstadoIntro = "cerrada" | "abriendo" | "terminada";

/**
 * Antes de mostrar cualquier pantalla, espera a saber si hay sesión.
 * La primera vez en la pestaña, esa espera la cubre la intro del rayo.
 */
export function Raiz() {
  const { estado, error, reintentar } = useSesion();
  const [intro, setIntro] = useState<EstadoIntro>(() => (introYaVista() ? "terminada" : "cerrada"));
  const abrirIntro = useCallback(() => setIntro("abriendo"), []);
  const terminarIntro = useCallback(() => setIntro("terminada"), []);

  let contenido: ReactNode;
  if (estado === "verificando") {
    contenido = <PantallaCarga mensaje="Recuperando tu sesión…" />;
  } else if (estado === "error") {
    // Temporal: en el paso de errores se reemplaza por la página de error
    contenido = (
      <main role="alert" style={{ margin: "auto", padding: 24, display: "grid", gap: 12, textAlign: "center" }}>
        <p>{error?.message}</p>
        <button type="button" onClick={reintentar}>
          Reintentar
        </button>
      </main>
    );
  } else {
    contenido = <Outlet />;
  }

  return (
    <>
      {/* La pantalla se monta recién cuando la cortina se abre, así sus animaciones se ven */}
      {intro !== "cerrada" && contenido}
      {intro !== "terminada" && (
        <IntroRayo listo={estado !== "verificando"} onAbrir={abrirIntro} onTerminar={terminarIntro} />
      )}
    </>
  );
}
