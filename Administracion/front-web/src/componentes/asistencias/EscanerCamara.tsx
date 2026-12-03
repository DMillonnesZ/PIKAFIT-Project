import jsQR from "jsqr";
import { useEffect, useRef, useState, type ReactNode } from "react";
import { IconoLinterna } from "@/componentes/ui/Iconos";
import { MarcoQrFoto } from "@/componentes/ui/MarcoQrFoto";
import estilos from "./EscanerCamara.module.css";

type Estado = "iniciando" | "activa" | "sin_permiso" | "sin_camara" | "no_disponible";

interface Props {
  /** false: la cámara sigue prendida pero no lee (mientras se registra una lectura). */
  leyendo: boolean;
  onLeer: (texto: string) => void;
  /** Botones extra en la fila de abajo (junto a la linterna). */
  acciones?: ReactNode;
}

/** La linterna solo existe en algunas cámaras (sobre todo de celulares): se pregunta a la cámara. */
function tieneLinterna(pista: MediaStreamTrack | null): boolean {
  const capacidades = pista?.getCapabilities?.() as { torch?: boolean } | undefined;
  return Boolean(capacidades?.torch);
}

const INTERVALO_MS = 180; // ~5 lecturas por segundo: suficiente y liviano
const ANCHO_ANALISIS = 640; // la imagen se reduce a este ancho antes de buscar el QR
const MAXIMO_RECORDADOS = 200;
/** Un pase sirve una vez: los ya enviados no se vuelven a mandar (aunque se cambie de pestaña y vuelva). */
const ENVIADOS = new Set<string>();

const MENSAJES: Record<Exclude<Estado, "activa" | "iniciando">, string> = {
  sin_permiso: "Permite el uso de la cámara en el navegador (icono junto a la dirección) y vuelve a intentarlo.",
  sin_camara: "No encontramos una cámara en este equipo. Conecta una o usa el lector QR.",
  no_disponible: "La cámara solo funciona en una conexión segura (https) o en este mismo equipo.",
};

/** Cámara del equipo que busca el pase QR del socio en cada cuadro y avisa el texto leído. */
export function EscanerCamara({ leyendo, onLeer, acciones }: Props) {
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
          const codigo = jsQR(imagen.data, ancho, alto, { inversionAttempts: "attemptBoth" });
          const texto = codigo?.data.trim();
          // El socio suele dejar el pase frente a la cámara: el mismo código no se manda otra vez
          if (texto && !ENVIADOS.has(texto)) {
            if (ENVIADOS.size >= MAXIMO_RECORDADOS) ENVIADOS.clear();
            ENVIADOS.add(texto);
            onLeerRef.current(texto);
          }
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
          video: { facingMode: { ideal: "environment" }, width: { ideal: 1280 }, height: { ideal: 720 } },
          audio: false,
        });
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
        const nombre = error instanceof DOMException ? error.name : "";
        setEstado(nombre === "NotFoundError" || nombre === "OverconstrainedError" ? "sin_camara" : "sin_permiso");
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
    <div className={estilos.escaner}>
      <div className={estilos.visor}>
        <video ref={video} className={estilos.video} muted playsInline aria-label="Vista de la cámara" />
        <canvas ref={lienzo} hidden />
        {estado === "activa" && (
          <div className={`${estilos.marco} ${leyendo ? "" : estilos.marcoPausado}`} aria-hidden="true">
            <span className={estilos.linea} />
          </div>
        )}
        {/* Sin imagen de la cámara: la foto con su recuadro; apagado si la cámara no se pudo usar */}
        {estado !== "activa" && <MarcoQrFoto apagado={problema !== null} />}
      </div>
      {estado === "iniciando" && (
        <p className={estilos.estado} role="status">
          Encendiendo la cámara…
        </p>
      )}
      {problema && (
        <div className={estilos.estado} role="alert">
          <p>{problema}</p>
          {estado !== "no_disponible" && (
            <button type="button" className={estilos.reintentar} onClick={() => setIntento((valor) => valor + 1)}>
              Reintentar
            </button>
          )}
        </div>
      )}
      {(conLinterna || acciones) && (
        <div className={estilos.acciones}>
          {conLinterna && (
            <button type="button" className={estilos.accion} aria-pressed={linterna} onClick={() => void cambiarLinterna()}>
              <IconoLinterna tamano={16} />
              {linterna ? "Apagar linterna" : "Activar linterna"}
            </button>
          )}
          {acciones}
        </div>
      )}
    </div>
  );
}
