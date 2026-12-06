import { useEffect, type ReactNode } from "react";
import { LogoPikafit } from "@/componentes/acceso/LogoPikafit";
import { RUTAS } from "@/rutas/rutas";
import { CONFIG_ERRORES, type TipoError } from "./configErrores";
import estilos from "./PaginaError.module.css";

interface Props {
  tipo: TipoError;
  /** Dirección visitada (solo en el 404). */
  ruta?: string;
  /** Id de la solicitud que falló (X-Request-ID del back): se muestra en el 500 y el 503. */
  idSolicitud?: string | null;
  /** Qué hacer al reintentar; si no se indica, recarga la página. */
  onReintentar?: () => void;
}

/**
 * Plantilla única de las páginas de error: fondo blanco, código grande, mensaje e ilustración.
 * Usa enlaces normales (no del enrutador) para funcionar también cuando la app entera falló.
 */
export function PaginaError({ tipo, ruta = "", idSolicitud, onReintentar }: Props) {
  const config = CONFIG_ERRORES[tipo];
  const reintentar = onReintentar ?? recargarPagina;
  const mostrarId = Boolean(idSolicitud) && (tipo === "500" || tipo === "503");

  // Sin conexión: al volver el internet se reintenta solo
  useEffect(() => {
    if (tipo !== "sin-conexion") return;
    window.addEventListener("online", reintentar);
    return () => window.removeEventListener("online", reintentar);
  }, [tipo, reintentar]);

  return (
    <main className={estilos.pagina}>
      <div className={estilos.contenido}>
        <div className={`${estilos.texto} anim-entrar-arriba`}>
          <LogoPikafit tema="claro" animado={false} />

          <div className={estilos.encabezado} aria-hidden="true">
            <p className={estilos.codigo}>{config.codigo}</p>
            <p className={estilos.etiqueta}>{config.etiqueta}</p>
          </div>

          <h1 className={estilos.titulo}>
            <span className="solo-lectores">
              {tipo === "sin-conexion" ? "Sin conexión: " : `Error ${config.codigo}: `}
            </span>
            {config.titulo}
          </h1>
          <p className={estilos.mensaje}>{formatearMensaje(config.mensaje, ruta)}</p>

          <div className={estilos.acciones}>
            {config.reintentable ? (
              <>
                <button type="button" className={estilos.botonPrincipal} onClick={reintentar}>
                  Reintentar
                </button>
                <a className={estilos.enlace} href={RUTAS.inicio}>
                  Ir al inicio
                </a>
              </>
            ) : (
              <a className={estilos.botonPrincipal} href={RUTAS.inicio}>
                {tipo === "403" ? "Volver al inicio" : "Ir al inicio"}
              </a>
            )}
          </div>

          {mostrarId && (
            <p className={estilos.idSolicitud}>
              Si el problema continúa, comparte este código con el soporte técnico:{" "}
              <code>{idSolicitud}</code>
            </p>
          )}

        </div>

        <img
          className={estilos.imagen}
          src={config.imagen}
          alt=""
          aria-hidden="true"
          decoding="async"
        />
      </div>
    </main>
  );
}

/** Reintento por defecto: vuelve a cargar la app (función fija para no repetir el efecto en cada render). */
function recargarPagina() {
  window.location.reload();
}

/** Reemplaza {ruta} por la dirección (en negrita) y resalta "Pikafit" como con plumón. */
function formatearMensaje(mensaje: string, ruta: string): ReactNode[] {
  return mensaje.split(/(\{ruta\}|Pikafit)/).map((parte, i) => {
    if (parte === "{ruta}") {
      return (
        <strong key={i} className={estilos.ruta}>
          {ruta || "/"}
        </strong>
      );
    }
    if (parte === "Pikafit") {
      return (
        <mark key={i} className={estilos.marca}>
          Pikafit
        </mark>
      );
    }
    return parte;
  });
}
