import type { Clinica } from "@/tipos/clinicas";
import type {
  Atencion,
  FiltrosAtenciones,
  PaginaAtenciones,
  QrAtencion,
  ResumenRecepcion,
} from "@/tipos/recepcion";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.recepcion;

/** Recepción de la clínica: solicitudes de los socios, el QR de atención y el historial. El back valida todo. */
export const recepcionServicio = {
  /** GET clinica: datos, horario y guía de su clínica. */
  async miClinica({ signal }: Opciones = {}): Promise<Clinica> {
    const { data } = await clienteHttp.get<Clinica>(rutas.miClinica, { signal });
    return data;
  },

  /** PATCH clinica: teléfono o correo (solo el administrador de la clínica). */
  async editarMiClinica(datos: Partial<Pick<Clinica, "telefono" | "correo">>): Promise<Clinica> {
    const { data } = await clienteHttp.patch<Clinica>(rutas.miClinica, datos);
    return data;
  },

  async resumen({ signal }: Opciones = {}): Promise<ResumenRecepcion> {
    const { data } = await clienteHttp.get<ResumenRecepcion>(rutas.resumen, { signal });
    return data;
  },

  /** GET clinica/atenciones/pendientes: los que pidieron su atención hoy, por orden de llegada (?dni). */
  async pendientes(dni: string, { signal }: Opciones = {}): Promise<Atencion[]> {
    const { data } = await clienteHttp.get<{ resultados: Atencion[] }>(rutas.pendientes, {
      params: dni ? { dni } : {},
      signal,
    });
    return data.resultados;
  },

  /** POST clinica/atenciones/<codigo>/qr: QR nuevo (el anterior deja de servir). */
  async generarQr(codigo: string): Promise<QrAtencion> {
    const { data } = await clienteHttp.post<QrAtencion>(rutas.qr(codigo));
    return data;
  },

  /** GET clinica/atenciones/<codigo>: para saber cuándo el socio escaneó el QR. */
  async atencion(codigo: string, { signal }: Opciones = {}): Promise<Atencion> {
    const { data } = await clienteHttp.get<Atencion>(rutas.atencion(codigo), { signal });
    return data;
  },

  /** GET clinica/atenciones: atendidas, la más reciente primero. */
  async historial(
    { dni, desde, hasta }: FiltrosAtenciones,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaAtenciones> {
    const { data } = await clienteHttp.get<PaginaAtenciones>(rutas.atenciones, {
      params: {
        ...(dni ? { dni } : {}),
        ...(desde ? { desde } : {}),
        ...(hasta ? { hasta } : {}),
        pagina,
        por_pagina: porPagina,
      },
      signal,
    });
    return data;
  },
};
