import { Outlet } from "react-router-dom";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useSesion } from "@/hooks/useSesion";
import { tipoDeError } from "@/paginas/errores/configErrores";
import { PaginaError } from "@/paginas/errores/PaginaError";

/** Antes de mostrar cualquier pantalla, espera a saber si hay sesión. */
export function Raiz() {
  const { estado, error, reintentar } = useSesion();

  if (estado === "verificando") return <PantallaCarga mensaje="Recuperando tu sesión…" />;
  if (estado === "error" && error) {
    // No se pudo consultar la sesión: sin conexión, 500 o 503, con "Reintentar"
    return <PaginaError tipo={tipoDeError(error)} idSolicitud={error.idSolicitud} onReintentar={reintentar} />;
  }
  return <Outlet />;
}
