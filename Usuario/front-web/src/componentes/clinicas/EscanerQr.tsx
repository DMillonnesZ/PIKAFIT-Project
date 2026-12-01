import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { Alerta } from "@/componentes/ui/Alerta";
import { CamaraQr } from "@/componentes/ui/CamaraQr";
import { IconoCerrar, IconoQr } from "@/componentes/ui/Iconos";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import estilos from "./EscanerQr.module.css";

type Fase = "leyendo" | "enviando" | "error";

interface Props {
  /** Clínica donde pidió la atención, si tiene una pendiente. */
  clinica?: string;
  /** Registra el QR leído; si no sirve, lanza el error del back. */
  onLeido: (texto: string) => Promise<void>;
  onCerrar: () => void;
}

/**
 * Ventana con la cámara para escanear el QR que la recepción muestra en su pantalla. Al leer uno lo envía al back y
 * deja de leer hasta tener la respuesta; si no sirve, muestra el motivo y se puede volver a escanear.
 */
export function EscanerQr({ clinica, onLeido, onCerrar }: Props) {
  const [fase, setFase] = useState<Fase>("leyendo");
  const [error, setError] = useState<string | null>(null);
  // Lo que se lee de la cámara llega varias veces por segundo: la fase se consulta sin esperar al render
  const faseActual = useRef(fase);
  useEffect(() => {
    faseActual.current = fase;
  }, [fase]);
  const cerrar = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    cerrar.current?.focus();
    const alPresionar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape" && faseActual.current !== "enviando") onCerrar();
    };
    document.addEventListener("keydown", alPresionar);
    return () => document.removeEventListener("keydown", alPresionar);
  }, [onCerrar]);

  async function leer(texto: string) {
    if (faseActual.current !== "leyendo") return;
    faseActual.current = "enviando";
    setFase("enviando");
    setError(null);
    try {
      await onLeido(texto);
    } catch (e) {
      // El motivo del QR (ajeno, vencido o de otra app) llega en su campo
      const errorApi = ErrorApi.desde(e);
      setError(errorApi.errorDe("qr") ?? errorApi.message);
      setFase("error");
    }
  }

  return createPortal(
    <div className={estilos.capa} onClick={() => fase !== "enviando" && onCerrar()}>
      <div
        className={estilos.ventana}
        role="dialog"
        aria-modal="true"
        aria-labelledby="escaner-titulo"
        aria-describedby="escaner-texto"
        onClick={(evento) => evento.stopPropagation()}
      >
        <header className={estilos.cabecera}>
          <span className={estilos.icono} aria-hidden="true">
            <IconoQr tamano={20} />
          </span>
          <div>
            <h2 id="escaner-titulo">Escanea el QR de recepción</h2>
            <p id="escaner-texto">
              {clinica
                ? `Muestra tu DNI en ${clinica} y apunta la cámara al QR que te muestren.`
                : "Apunta la cámara al QR que te muestran en la recepción de la clínica."}
            </p>
          </div>
          <button
            ref={cerrar}
            type="button"
            className={estilos.cerrar}
            onClick={onCerrar}
            disabled={fase === "enviando"}
            aria-label="Cerrar"
          >
            <IconoCerrar tamano={18} />
          </button>
        </header>

        <CamaraQr leyendo={fase === "leyendo"} onLeer={(texto) => void leer(texto)} />

        <div className={estilos.estado} aria-live="polite">
          {fase === "enviando" && (
            <p className={estilos.enviando}>
              <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" />
              Registrando tu atención…
            </p>
          )}
          {fase === "error" && error && (
            <>
              <Alerta>
                <span>{error}</span>
              </Alerta>
              <button type="button" className={estilos.otraVez} onClick={() => setFase("leyendo")}>
                Escanear de nuevo
              </button>
            </>
          )}
        </div>
      </div>
    </div>,
    document.body,
  );
}
