import type { ComponentProps } from "react";
import { createPortal } from "react-dom";
import type { ErrorApi } from "@/servicios/http/ErrorApi";
import { tipoDeErrorDeCarga } from "./configErrores";
import { PaginaError } from "./PaginaError";
import estilos from "./ErrorPantallaCompleta.module.css";

/**
 * Página de error a pantalla completa, por encima del panel (barra lateral incluida).
 * Se dibuja en el body para que ningún contenedor del panel la recorte.
 */
export function ErrorPantallaCompleta(props: ComponentProps<typeof PaginaError>) {
  return createPortal(
    <div className={estilos.capa}>
      <PaginaError {...props} />
    </div>,
    document.body,
  );
}

interface PropsErrorDeCarga {
  error: ErrorApi;
  onReintentar: () => void;
}

/** No se pudieron cargar los datos de una pantalla: su página de error (500, 503, sin conexión…) con "Reintentar". */
export function ErrorDeCarga({ error, onReintentar }: PropsErrorDeCarga) {
  return (
    <ErrorPantallaCompleta
      tipo={tipoDeErrorDeCarga(error)}
      idSolicitud={error.idSolicitud}
      onReintentar={onReintentar}
    />
  );
}
