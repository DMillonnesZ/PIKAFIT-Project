import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

/** El pase de asistencia: el texto del QR y cuántos segundos dura (se cuentan desde que llega). */
export interface Pase {
  qr: string;
  segundos: number;
}

export const paseServicio = {
  /** QR nuevo de un solo uso (el anterior deja de servir). */
  async generar(): Promise<Pase> {
    const { data } = await clienteHttp.post<Pase>(ENDPOINTS.pase);
    return data;
  },
};
