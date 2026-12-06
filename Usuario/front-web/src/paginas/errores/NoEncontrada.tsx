import { useLocation } from "react-router-dom";
import { PaginaError } from "./PaginaError";

/** 404: cualquier dirección que no existe en el portal. */
export function NoEncontrada() {
  const { pathname } = useLocation();
  return <PaginaError tipo="404" ruta={pathname} />;
}
