import { useEffect, useRef, useState } from "react";
import { aWav } from "@/utils/audioWav";

/** Menos que esto se toma como un toque sin querer y no se envía. */
const MINIMO_MS = 600;
/** Cuántos puntos tiene la línea que se mueve con la voz y cada cuánto avanza. */
const PUNTOS_VOZ = 40;
const PASO_MS = 70;
const SILENCIO = (): number[] => Array.from({ length: PUNTOS_VOZ }, () => 0);

/**
 * Graba la voz del socio con el micrófono hasta `maximoSegundos` (al llegar, se detiene y se envía sola) y entrega el
 * audio en WAV a `alTerminar`. `niveles` (0 a 1, el más reciente al final) dibuja la línea de puntos que sigue la voz.
 */
export function useGrabadora(maximoSegundos: number, alTerminar: (audio: Blob) => void) {
  const [grabando, setGrabando] = useState(false);
  const [segundos, setSegundos] = useState(0);
  const [error, setError] = useState("");
  const [niveles, setNiveles] = useState<number[]>(SILENCIO);
  const grabadora = useRef<MediaRecorder | null>(null);
  const enviarAlParar = useRef(false);
  const terminar = useRef(alTerminar);

  useEffect(() => {
    terminar.current = alTerminar;
  }, [alTerminar]);

  // Al salir de la pantalla se suelta el micrófono
  useEffect(() => () => detener(false), []);

  async function iniciar() {
    if (grabadora.current) return;
    setError("");
    if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === "undefined") {
      setError("Tu navegador no permite grabar audio.");
      return;
    }
    let microfono: MediaStream;
    try {
      microfono = await navigator.mediaDevices.getUserMedia({ audio: true });
    } catch {
      setError("Permite el micrófono en tu navegador para hablarle al coach.");
      return;
    }
    const partes: Blob[] = [];
    const inicio = Date.now();
    const dejarDeMedir = medirVoz(microfono);
    const nueva = new MediaRecorder(microfono);
    const reloj = window.setInterval(() => {
      const transcurridos = Math.floor((Date.now() - inicio) / 1000);
      setSegundos(transcurridos);
      if (transcurridos >= maximoSegundos) detener(true);
    }, 250);
    nueva.ondataavailable = (evento) => partes.push(evento.data);
    nueva.onstop = () => {
      window.clearInterval(reloj);
      dejarDeMedir();
      microfono.getTracks().forEach((pista) => pista.stop());
      grabadora.current = null;
      setGrabando(false);
      setSegundos(0);
      if (!enviarAlParar.current || Date.now() - inicio < MINIMO_MS) return;
      aWav(new Blob(partes, { type: nueva.mimeType }))
        .then((audio) => terminar.current(audio))
        .catch(() => setError("No se pudo leer el audio. Vuelve a grabarlo."));
    };
    grabadora.current = nueva;
    enviarAlParar.current = false;
    nueva.start();
    setGrabando(true);
  }

  /** Qué tan fuerte habla, unas 14 veces por segundo. Devuelve cómo dejar de medir. */
  function medirVoz(microfono: MediaStream): () => void {
    const contexto = new AudioContext();
    const analizador = contexto.createAnalyser();
    analizador.fftSize = 512;
    contexto.createMediaStreamSource(microfono).connect(analizador);
    const muestras = new Uint8Array(analizador.fftSize);
    let marco = 0;
    let ultimo = 0;
    const medir = (ahora: number) => {
      marco = requestAnimationFrame(medir);
      if (ahora - ultimo < PASO_MS) return;
      ultimo = ahora;
      analizador.getByteTimeDomainData(muestras);
      let suma = 0;
      for (const muestra of muestras) suma += ((muestra - 128) / 128) ** 2;
      // La raíz levanta la voz baja; por debajo del umbral es ruido de fondo
      const volumen = Math.sqrt(suma / muestras.length);
      const nivel = volumen < 0.01 ? 0 : Math.min(1, Math.sqrt(volumen) * 2.2);
      setNiveles((anteriores) => [...anteriores.slice(1), nivel]);
    };
    marco = requestAnimationFrame(medir);
    return () => {
      cancelAnimationFrame(marco);
      void contexto.close();
      setNiveles(SILENCIO());
    };
  }

  /** enviar: true para mandar lo grabado, false para descartarlo. */
  function detener(enviar: boolean) {
    const actual = grabadora.current;
    if (!actual || actual.state === "inactive") return;
    enviarAlParar.current = enviar;
    actual.stop();
  }

  return { grabando, segundos, error, niveles, iniciar, detener };
}
