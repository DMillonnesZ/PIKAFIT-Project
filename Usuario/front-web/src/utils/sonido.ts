/**
 * Sonido corto al avanzar un paso del chequeo (dos notas que suben), generado con Web Audio: no necesita archivos.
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
