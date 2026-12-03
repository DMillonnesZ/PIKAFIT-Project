/**
 * Sonidos cortos generados con Web Audio (no necesitan archivos): al avanzar un paso del chequeo y al llegar un
 * comunicado nuevo.
 * Los navegadores solo dejan sonar después de que el socio tocó la página; el primer toque o tecla lo habilita.
 */

let contexto: AudioContext | null = null;

function obtenerContexto(): AudioContext | null {
  if (typeof window === "undefined" || !("AudioContext" in window)) return null;
  contexto ??= new AudioContext();
  return contexto;
}

/** Se habilita con la primera interacción del socio (clic, toque o tecla). */
function habilitar() {
  void obtenerContexto()?.resume().catch(() => undefined);
  window.removeEventListener("pointerdown", habilitar);
  window.removeEventListener("keydown", habilitar);
}

if (typeof window !== "undefined") {
  window.addEventListener("pointerdown", habilitar);
  window.addEventListener("keydown", habilitar);
}

/** Dos notas suaves hacia arriba. Si el navegador aún no deja sonar, no pasa nada. */
export function sonarAvance(): void {
  const audio = obtenerContexto();
  if (!audio || audio.state !== "running" || document.visibilityState !== "visible") return;
  const inicio = audio.currentTime;
  [
    { frecuencia: 660, desde: 0 },
    { frecuencia: 990, desde: 0.12 },
  ].forEach(({ frecuencia, desde }) => {
    const nota = audio.createOscillator();
    const volumen = audio.createGain();
    nota.type = "sine";
    nota.frequency.value = frecuencia;
    volumen.gain.setValueAtTime(0.0001, inicio + desde);
    volumen.gain.exponentialRampToValueAtTime(0.18, inicio + desde + 0.02);
    volumen.gain.exponentialRampToValueAtTime(0.0001, inicio + desde + 0.32);
    nota.connect(volumen).connect(audio.destination);
    nota.start(inicio + desde);
    nota.stop(inicio + desde + 0.35);
  });
}

/** Campanita de comunicado nuevo: tres notas que bajan y suben, un poco más larga que la del avance. */
export function sonarAviso(): void {
  const audio = obtenerContexto();
  if (!audio || audio.state !== "running") return;
  const inicio = audio.currentTime;
  [
    { frecuencia: 1046.5, desde: 0 },
    { frecuencia: 784, desde: 0.14 },
    { frecuencia: 1318.5, desde: 0.28 },
  ].forEach(({ frecuencia, desde }) => {
    const nota = audio.createOscillator();
    const volumen = audio.createGain();
    nota.type = "triangle";
    nota.frequency.value = frecuencia;
    volumen.gain.setValueAtTime(0.0001, inicio + desde);
    volumen.gain.exponentialRampToValueAtTime(0.22, inicio + desde + 0.015);
    volumen.gain.exponentialRampToValueAtTime(0.0001, inicio + desde + 0.5);
    nota.connect(volumen).connect(audio.destination);
    nota.start(inicio + desde);
    nota.stop(inicio + desde + 0.55);
  });
}
