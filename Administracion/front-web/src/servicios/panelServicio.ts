import type { ResumenGimnasio } from "@/tipos/panel";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

/** Llamadas a la API de la pantalla de Inicio. Devuelven los datos listos o lanzan un ErrorApi. */
export const panelServicio = {
  /** GET panel/resumen: los bloques de Inicio con los datos del gimnasio (solo administrador del gimnasio). */
  async resumen({ signal }: Opciones = {}): Promise<ResumenGimnasio> {
    const { data } = await clienteHttp.get<ResumenGimnasio>(ENDPOINTS.panel.resumen, { signal });
    return data;
  },
};
