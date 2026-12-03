import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

/** Un comunicado para mostrar como notificación (back de Usuario: ComunicadoResponse). */
export interface AvisoComunicado {
  identificador: string;
  titulo: string;
  mensaje: string;
  tipo: "aviso" | "promocion" | "evento" | "mantenimiento";
  tipo_texto: string;
}

export interface Avisos {
  comunicados: AvisoComunicado[];
  /** Va como desde en la siguiente consulta: cada aviso se muestra una sola vez. */
  revisado_en: string;
}

/** Comunicados nuevos con "Avisar al celular" desde la última consulta de este navegador. */
export const avisosServicio = {
  async nuevos(desde: string | null): Promise<Avisos> {
    const { data } = await clienteHttp.get<Avisos>(ENDPOINTS.comunicados.avisos, {
      params: desde ? { desde } : undefined,
    });
    return data;
  },
};
