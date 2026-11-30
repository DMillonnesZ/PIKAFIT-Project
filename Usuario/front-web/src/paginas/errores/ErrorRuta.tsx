import { useRouteError } from "react-router-dom";
import { PaginaError } from "./PaginaError";

/** Si una pantalla falla al dibujarse, el enrutador muestra esta página en vez de la suya por defecto. */
export function ErrorRuta() {
  const error = useRouteError();
  if (import.meta.env.DEV) console.error(error);
  return <PaginaError tipo="500" />;
}
