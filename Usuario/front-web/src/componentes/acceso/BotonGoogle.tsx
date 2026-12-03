import { useEffect, useRef, useState } from "react";
import { GOOGLE_CLIENT_ID } from "@/config/env";
import { cargarGoogle } from "@/utils/googleIdentidad";
import estilos from "./BotonGoogle.module.css";

interface Props {
  /** Token firmado que entrega Google al elegir la cuenta. */
  onCredencial: (credencial: string) => void;
  deshabilitado?: boolean;
  /** Antepone la línea "— o —" (solo aparece si el botón también aparece). */
  separador?: boolean;
}

/** Medidas del botón que dibuja Google: como máximo 400 px de ancho y 40 px de alto (tamaño "large"). */
const ANCHO_GOOGLE = 400;
const ALTO_GOOGLE = 40;

/** Logo "G" de Google con sus colores oficiales. */
function LogoGoogle() {
  return (
    <svg className={estilos.logo} viewBox="0 0 48 48" aria-hidden="true">
      <path
        className={estilos.rojo}
        d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
      />
      <path
        className={estilos.azul}
        d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
      />
      <path
        className={estilos.amarillo}
        d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
      />
      <path
        className={estilos.verde}
        d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
      />
    </svg>
  );
}

/**
 * "Continuar con Google" con el diseño del login: el logo oficial y el texto sobre un botón oscuro del ancho del
 * formulario. Encima va, invisible, el botón que dibuja Google (iframe): es el que recibe el clic y abre la ventana
 * para elegir la cuenta. Sin ID de cliente configurado, o si el script no carga, no se muestra nada.
 */
export function BotonGoogle({ onCredencial, deshabilitado = false, separador = false }: Props) {
  const marco = useRef<HTMLDivElement>(null);
  const contenedor = useRef<HTMLDivElement>(null);
  const alElegir = useRef(onCredencial);
  const [disponible, setDisponible] = useState(GOOGLE_CLIENT_ID !== null);
  const [listo, setListo] = useState(false);

  // Google guarda el callback al inicializarse: se lee siempre el último que pasó el padre
  useEffect(() => {
    alElegir.current = onCredencial;
  }, [onCredencial]);

  useEffect(() => {
    const elemento = contenedor.current;
    const caja = marco.current;
    if (!GOOGLE_CLIENT_ID || !elemento || !caja) return;
    let vigente = true;

    // El botón de Google se estira para cubrir todo el nuestro (aunque mida más de 400 px o más de 40 px de alto)
    const ajustar = () => {
      const { width, height } = caja.getBoundingClientRect();
      const ancho = Math.min(ANCHO_GOOGLE, Math.round(width));
      elemento.style.width = `${ancho}px`;
      elemento.style.transform = `scale(${width / ancho}, ${height / ALTO_GOOGLE})`;
    };
    const observador = new ResizeObserver(ajustar);

    cargarGoogle()
      .then((google) => {
        if (!vigente) return;
        google.initialize({
          client_id: GOOGLE_CLIENT_ID!,
          callback: (respuesta) => alElegir.current(respuesta.credential),
          ux_mode: "popup",
          auto_select: false,
          cancel_on_tap_outside: true,
        });
        google.renderButton(elemento, {
          type: "standard",
          theme: "outline",
          size: "large",
          shape: "pill",
          text: "continue_with",
          logo_alignment: "center",
          width: Math.min(ANCHO_GOOGLE, Math.round(caja.getBoundingClientRect().width)),
          locale: "es",
        });
        ajustar();
        observador.observe(caja);
        setListo(true);
      })
      .catch(() => {
        if (vigente) setDisponible(false);
      });

    return () => {
      vigente = false;
      observador.disconnect();
    };
  }, []);

  if (!disponible) return null;

  return (
    <>
      {separador && (
        <p className={estilos.separador}>
          <span>o</span>
        </p>
      )}
      <div
        ref={marco}
        className={`${estilos.google} ${listo ? "" : estilos.cargando} ${deshabilitado ? estilos.deshabilitado : ""}`}
        aria-busy={deshabilitado || !listo}
      >
        <span className={estilos.cara} aria-hidden="true">
          <LogoGoogle />
          Continuar con Google
        </span>
        <div ref={contenedor} className={estilos.oficial} />
      </div>
    </>
  );
}
