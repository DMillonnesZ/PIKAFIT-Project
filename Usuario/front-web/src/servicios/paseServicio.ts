import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

/** El pase de asistencia: el texto del QR, cuándo vence y cada cuántos segundos pedir otro. */
export interface Pase {
  qr: string;
  expira_en: string;
  segundos: number;
}

export const paseServicio = {
  /** QR nuevo de un solo uso (el anterior deja de servir). */
  async generar(): Promise<Pase> {
    const { data } = await clienteHttp.post<Pase>(ENDPOINTS.pase);
    return data;
  },
};
