import { useCallback, useState, type ReactNode } from "react";
import { Outlet } from "react-router-dom";
import { IntroRayo } from "@/componentes/acceso/IntroRayo";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useSesion } from "@/hooks/useSesion";
import { tipoDeError } from "@/paginas/errores/configErrores";
import { PaginaError } from "@/paginas/errores/PaginaError";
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
  } else if (estado === "error" && error) {
    // No se pudo consultar la sesión: sin conexión, 500 o 503, con "Reintentar"
    contenido = (
      <PaginaError tipo={tipoDeError(error)} idSolicitud={error.idSolicitud} onReintentar={reintentar} />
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
