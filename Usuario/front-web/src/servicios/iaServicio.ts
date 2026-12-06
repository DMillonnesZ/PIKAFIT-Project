import type { CatalogoRutinas, MensajeCoach, Objetivo, Recomendacion, RutinaDetalle } from "@/tipos/ia";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

interface Envio extends Opciones {
  /** Fotos o PDF del último mensaje. */
  adjuntos?: File[];
  /** Uno de los tres modelos gratuitos: rapido (por defecto), equilibrado o profundo. */
  modelo?: string;
}

/** El back no acepta mensajes vacíos en la conversación: los que fueron solo archivos se describen. */
function textoParaEnviar(mensaje: MensajeCoach): string {
  if (mensaje.texto.trim() || !mensaje.adjuntos?.length) return mensaje.texto;
  return `(Te envié: ${mensaje.adjuntos.join(", ")})`;
}

const rutas = ENDPOINTS.ia;
/** La IA puede tardar en leer varios PDF: se espera más que en el resto de la app. */
const ESPERA_IA = 70_000;

/** Catálogo de rutinas del gimnasio, Rutina de hoy (análisis de resultados con IA) y Coach IA. Devuelve los datos listos o lanza un ErrorApi. */
export const iaServicio = {
  async recomendacion({ signal }: Opciones = {}): Promise<Recomendacion> {
    const { data } = await clienteHttp.get<Recomendacion>(rutas.recomendacion, { signal });
    return data;
  },

  /** Las rutinas del gimnasio (las publica el panel), marcadas con su último análisis. */
  async catalogo({ signal }: Opciones = {}): Promise<CatalogoRutinas> {
    const { data } = await clienteHttp.get<CatalogoRutinas>(rutas.rutinas, { signal });
    return data;
  },

  /** Una rutina del gimnasio con sus ejercicios. */
  async rutina(codigo: string, { signal }: Opciones = {}): Promise<RutinaDetalle> {
    const { data } = await clienteHttp.get<RutinaDetalle>(rutas.rutina(codigo), { signal });
    return data;
  },

  /** Analiza sus resultados más recientes con las rutinas del gimnasio. */
  async analizar(objetivo: Objetivo | null, { signal }: Opciones = {}): Promise<Recomendacion> {
    const { data } = await clienteHttp.post<Recomendacion>(
      rutas.recomendacion,
      objetivo ? { objetivo } : {},
      { signal, timeout: ESPERA_IA },
    );
    return data;
  },

  /**
   * La conversación completa (la guarda la pantalla); el último mensaje es del socio y va vacío si solo envía archivos,
   * que van aparte. Devuelve la respuesta del coach.
   */
  async preguntar(mensajes: MensajeCoach[], { adjuntos = [], modelo, signal }: Envio = {}): Promise<string> {
    const ultimo = mensajes.length - 1;
    // Los mensajes vacíos de antes no aportan nada: solo el último puede ir sin texto (si lleva archivos)
    const conversacion = mensajes
      .map((mensaje, indice) => ({
        rol: mensaje.rol,
        texto: indice === ultimo ? mensaje.texto : textoParaEnviar(mensaje),
      }))
      .filter((mensaje, indice) => indice === ultimo || mensaje.texto.trim());
    const formulario = new FormData();
    formulario.append("conversacion", new Blob([JSON.stringify({ mensajes: conversacion, modelo })], { type: "application/json" }));
    adjuntos.forEach((archivo) => formulario.append("adjuntos", archivo));
    const { data } = await clienteHttp.post<{ respuesta: string }>(rutas.coach, formulario, {
      signal,
      timeout: ESPERA_IA,
    });
    return data.respuesta;
  },

  /** Lo que el socio dictó (WAV), en texto, para ponerlo en su caja de mensaje. */
  async transcribir(audio: Blob, { signal }: Opciones = {}): Promise<string> {
    const formulario = new FormData();
    formulario.append("audio", audio, "audio.wav");
    const { data } = await clienteHttp.post<{ texto: string }>(rutas.transcripcion, formulario, {
      signal,
      timeout: ESPERA_IA,
    });
    return data.texto;
  },
};
