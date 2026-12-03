/** Frecuencia del audio que se envía al coach: suficiente para la voz y liviano (un minuto ≈ 1,9 MB). */
const FRECUENCIA = 16_000;

/**
 * Convierte lo grabado por el navegador (WebM u Ogg, según el navegador) en WAV mono de 16 bits, el formato que
 * entiende la IA.
 */
export async function aWav(grabacion: Blob): Promise<Blob> {
  const contexto = new AudioContext();
  try {
    const original = await contexto.decodeAudioData(await grabacion.arrayBuffer());
    const muestras = Math.max(1, Math.ceil(original.duration * FRECUENCIA));
    const mono = new OfflineAudioContext(1, muestras, FRECUENCIA);
    const fuente = mono.createBufferSource();
    fuente.buffer = original;
    fuente.connect(mono.destination);
    fuente.start();
    return codificar((await mono.startRendering()).getChannelData(0));
  } finally {
    void contexto.close();
  }
}

/** Cabecera RIFF de 44 bytes y las muestras en PCM de 16 bits. */
function codificar(muestras: Float32Array): Blob {
  const datos = new DataView(new ArrayBuffer(44 + muestras.length * 2));
  const texto = (posicion: number, valor: string) => {
    for (let i = 0; i < valor.length; i++) datos.setUint8(posicion + i, valor.charCodeAt(i));
  };
  texto(0, "RIFF");
  datos.setUint32(4, 36 + muestras.length * 2, true);
  texto(8, "WAVE");
  texto(12, "fmt ");
  datos.setUint32(16, 16, true);
  datos.setUint16(20, 1, true);
  datos.setUint16(22, 1, true);
  datos.setUint32(24, FRECUENCIA, true);
  datos.setUint32(28, FRECUENCIA * 2, true);
  datos.setUint16(32, 2, true);
  datos.setUint16(34, 16, true);
  texto(36, "data");
  datos.setUint32(40, muestras.length * 2, true);
  muestras.forEach((muestra, indice) => {
    const limitada = Math.max(-1, Math.min(1, muestra));
    datos.setInt16(44 + indice * 2, limitada < 0 ? limitada * 0x8000 : limitada * 0x7fff, true);
  });
  return new Blob([datos], { type: "audio/wav" });
}
