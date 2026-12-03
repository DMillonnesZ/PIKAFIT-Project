import type { MisResultados } from "@/tipos/resultados";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.resultados;

/** Resultados médicos del socio (PDF). Devuelve los datos listos o lanza un ErrorApi. */
export const resultadosServicio = {
  async ver({ signal }: Opciones = {}): Promise<MisResultados> {
    const { data } = await clienteHttp.get<MisResultados>(rutas.lista, { signal });
    return data;
  },

  /**
   * POST resultados (multipart, campo "archivos"): si uno no es válido, no se guarda ninguno. onProgreso recibe cuánto
   * se envió (0 a 1) para las barras de la pantalla.
   */
  async subir(
    archivos: File[],
    { signal, onProgreso }: Opciones & { onProgreso?: (fraccion: number) => void } = {},
  ): Promise<MisResultados> {
    const formulario = new FormData();
    archivos.forEach((archivo) => formulario.append("archivos", archivo));
    const { data } = await clienteHttp.post<MisResultados>(rutas.lista, formulario, {
      timeout: 120_000,
      signal,
      onUploadProgress: (evento) => {
        if (onProgreso && evento.total) onProgreso(evento.loaded / evento.total);
      },
    });
    return data;
  },

  /** El PDF como archivo del navegador, para abrirlo en otra pestaña (la descarga lleva el token). */
  async archivo(codigo: string): Promise<Blob> {
    const { data } = await clienteHttp.get<Blob>(rutas.archivo(codigo), {
      responseType: "blob",
      headers: { Accept: "application/pdf" },
      timeout: 60_000,
    });
    return data;
  },

  async eliminar(codigo: string): Promise<MisResultados> {
    const { data } = await clienteHttp.delete<MisResultados>(rutas.eliminar(codigo));
    return data;
  },
};
