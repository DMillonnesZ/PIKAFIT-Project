import jsQR from "jsqr";
import { useEffect, useRef, useState } from "react";
import { IconoCelular, IconoLinterna } from "./Iconos";
import estilos from "./CamaraQr.module.css";

type Estado = "iniciando" | "activa" | "sin_permiso" | "sin_trasera" | "no_disponible";

interface Props {
  /** false: la cámara sigue prendida pero no lee (mientras se envía una lectura o se muestra un aviso). */
  leyendo: boolean;
  onLeer: (texto: string) => void;
}

/** La linterna solo existe en algunas cámaras (sobre todo de celulares): se pregunta a la cámara. */
function tieneLinterna(pista: MediaStreamTrack | null): boolean {
  const capacidades = pista?.getCapabilities?.() as { torch?: boolean } | undefined;
  return Boolean(capacidades?.torch);
}

const INTERVALO_MS = 180; // ~5 lecturas por segundo: suficiente y liviano
const ANCHO_ANALISIS = 640; // la imagen se reduce a este ancho antes de buscar el QR

const MENSAJES: Record<Exclude<Estado, "activa" | "iniciando">, string> = {
  sin_permiso: "Permite el uso de la cámara en el navegador (icono junto a la dirección) y vuelve a intentarlo.",
  sin_trasera:
    "El QR se escanea con la cámara trasera de tu celular. Este equipo solo tiene cámara frontal: " +
    "abre PikaFit en tu celular.",
  no_disponible: "Tu navegador no permite usar la cámara aquí. Abre PikaFit en tu celular para escanear el QR.",
};

/** Solo se puede reintentar si faltó el permiso; sin cámara trasera o sin cámara en el navegador, no hay cómo. */
const CON_REINTENTO: Estado[] = ["sin_permiso"];

/**
 * Cámara trasera del celular que busca un QR en cada cuadro y avisa el texto leído. Solo la trasera: si el equipo
 * únicamente tiene la frontal (la cámara web de una laptop), no se enciende y se avisa que use su celular.
 */
export function CamaraQr({ leyendo, onLeer }: Props) {
  const video = useRef<HTMLVideoElement>(null);
  const lienzo = useRef<HTMLCanvasElement>(null);
  const leyendoRef = useRef(leyendo);
  const onLeerRef = useRef(onLeer);
  const [estado, setEstado] = useState<Estado>("iniciando");
  const [intento, setIntento] = useState(0);
  const pista = useRef<MediaStreamTrack | null>(null);
  const [conLinterna, setConLinterna] = useState(false);
  const [linterna, setLinterna] = useState(false);

  useEffect(() => {
    leyendoRef.current = leyendo;
    onLeerRef.current = onLeer;
  });

  useEffect(() => {
    let flujo: MediaStream | null = null;
    let temporizador = 0;
    let cancelado = false;

    function analizar() {
      const elemento = video.current;
      const canvas = lienzo.current;
      if (!cancelado && elemento && canvas && leyendoRef.current && elemento.readyState >= 2) {
        const escala = Math.min(1, ANCHO_ANALISIS / elemento.videoWidth);
        const ancho = Math.round(elemento.videoWidth * escala);
        const alto = Math.round(elemento.videoHeight * escala);
        canvas.width = ancho;
        canvas.height = alto;
        const contexto = canvas.getContext("2d", { willReadFrequently: true });
        if (contexto && ancho && alto) {
          contexto.drawImage(elemento, 0, 0, ancho, alto);
          const imagen = contexto.getImageData(0, 0, ancho, alto);
          const texto = jsQR(imagen.data, ancho, alto, { inversionAttempts: "attemptBoth" })?.data.trim();
          if (texto) onLeerRef.current(texto);
        }
      }
      if (!cancelado) temporizador = window.setTimeout(analizar, INTERVALO_MS);
    }

    async function iniciar() {
      if (!navigator.mediaDevices?.getUserMedia) {
        setEstado("no_disponible");
        return;
      }
      setEstado("iniciando");
      try {
        flujo = await navigator.mediaDevices.getUserMedia({
          video: { facingMode: { exact: "environment" }, width: { ideal: 1280 }, height: { ideal: 720 } },
          audio: false,
        });
        // Algún navegador ignora "exact": si la cámara dice que es la frontal, se apaga y se avisa
        const lado = flujo.getVideoTracks()[0]?.getSettings().facingMode;
        if (lado && lado !== "environment") {
          flujo.getTracks().forEach((actual) => actual.stop());
          flujo = null;
          if (!cancelado) setEstado("sin_trasera");
          return;
        }
        if (cancelado || !video.current) {
          flujo.getTracks().forEach((actual) => actual.stop());
          return;
        }
        video.current.srcObject = flujo;
        pista.current = flujo.getVideoTracks()[0] ?? null;
        setConLinterna(tieneLinterna(pista.current));
        setLinterna(false);
        await video.current.play().catch(() => undefined);
        setEstado("activa");
        analizar();
      } catch (error) {
        if (cancelado) return;
        // Sin cámara trasera (o sin cámara): el navegador no encuentra una que cumpla "environment"
        const nombre = error instanceof DOMException ? error.name : "";
        setEstado(nombre === "NotFoundError" || nombre === "OverconstrainedError" ? "sin_trasera" : "sin_permiso");
      }
    }

    void iniciar();
    return () => {
      cancelado = true;
      window.clearTimeout(temporizador);
      flujo?.getTracks().forEach((actual) => actual.stop());
      pista.current = null;
    };
  }, [intento]);

  async function cambiarLinterna() {
    const encendida = !linterna;
    try {
      await pista.current?.applyConstraints({ advanced: [{ torch: encendida } as MediaTrackConstraintSet] });
      setLinterna(encendida);
    } catch {
      setConLinterna(false); // la cámara dijo que tenía y no respondió
    }
  }

  const problema = estado !== "activa" && estado !== "iniciando" ? MENSAJES[estado] : null;

  return (
    <div className={estilos.camara}>
      <div className={estilos.visor}>
        <video ref={video} className={estilos.video} muted playsInline aria-label="Vista de la cámara" />
        <canvas ref={lienzo} hidden />
        {estado === "activa" && (
          <div className={`${estilos.marco} ${leyendo ? "" : estilos.marcoPausado}`} aria-hidden="true">
            <span className={estilos.linea} />
          </div>
        )}
        {/* Sin imagen de la cámara: la foto con su recuadro; apagado si la cámara no se pudo usar */}
        {estado !== "activa" && (
          <div
            className={`${estilos.marco} ${estilos.marcoFoto} ${problema ? estilos.marcoApagado : ""}`}
            aria-hidden="true"
          >
            <span className={estilos.linea} />
          </div>
        )}
      </div>
      {estado === "iniciando" && (
        <p className={estilos.aviso} role="status">
          Encendiendo la cámara…
        </p>
      )}
      {problema && (
        <div className={estilos.aviso} role="alert">
          {estado === "sin_trasera" && (
            <>
              <span className={estilos.iconoAviso} aria-hidden="true">
                <IconoCelular tamano={26} />
              </span>
              <strong>Usa tu celular</strong>
            </>
          )}
          <p>{problema}</p>
          {CON_REINTENTO.includes(estado) && (
            <button type="button" className={estilos.reintentar} onClick={() => setIntento((valor) => valor + 1)}>
              Reintentar
            </button>
          )}
        </div>
      )}
      {conLinterna && (
        <button
          type="button"
          className={estilos.linterna}
          aria-pressed={linterna}
          onClick={() => void cambiarLinterna()}
        >
          <IconoLinterna tamano={16} />
          {linterna ? "Apagar linterna" : "Activar linterna"}
        </button>
      )}
    </div>
  );
}
