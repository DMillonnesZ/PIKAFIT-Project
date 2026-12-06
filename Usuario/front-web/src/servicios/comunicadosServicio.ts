import type { Comunicado, PaginaComunicados } from "@/tipos/comunicados";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.comunicados;

/** Los comunicados publicados para su sede y para todas: los escribe el panel. */
export const comunicadosServicio = {
  /** Del más reciente al más antiguo, de 20 en 20 (pagina empieza en 1). */
  async listar(pagina: number, { signal }: Opciones = {}): Promise<PaginaComunicados> {
    const { data } = await clienteHttp.get<PaginaComunicados>(rutas.lista, { params: { pagina }, signal });
    return data;
  },

  /** Cuántos publicaron desde que abrió sus comunicados por última vez. */
  async noLeidos({ signal }: Opciones = {}): Promise<number> {
    const { data } = await clienteHttp.get<{ cantidad: number }>(rutas.noLeidos, { signal });
    return data.cantidad;
  },

  /** Abrió sus comunicados: el número vuelve a 0. */
  async marcarVistos(): Promise<void> {
    await clienteHttp.post(rutas.vistos);
  },

  async detalle(identificador: string, { signal }: Opciones = {}): Promise<Comunicado> {
    const { data } = await clienteHttp.get<Comunicado>(rutas.detalle(identificador), { signal });
    return data;
  },
};
