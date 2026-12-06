import type { Clinica } from "@/tipos/clinicas";
import type { DiasPanel, PaginaSociosAtendidos, PanelClinica, VisitasSocio } from "@/tipos/panelClinica";
import type { Atencion, FiltrosAtenciones, PaginaAtenciones, QrAtencion, ResumenRecepcion } from "@/tipos/recepcion";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

/** Lo que el administrador de la clínica cambia de su clínica: contacto, horario y guía del socio. */
export type CambiosMiClinica = Partial<Pick<Clinica, "telefono" | "correo" | "horario" | "requisitos">>;

const rutas = ENDPOINTS.recepcion;

/** ?dni, desde, hasta (solo los que tienen valor), pagina y por_pagina. */
function parametros({ dni, desde, hasta }: FiltrosAtenciones, pagina: number, porPagina: number) {
  return {
    ...(dni ? { dni } : {}),
    ...(desde ? { desde } : {}),
    ...(hasta ? { hasta } : {}),
    pagina,
    por_pagina: porPagina,
  };
}

/** Personal de la clínica: recepción, historial, estadísticas y su clínica. El back valida todo. */
export const recepcionServicio = {
  /** GET clinica: datos, horario y guía de su clínica. */
  async miClinica({ signal }: Opciones = {}): Promise<Clinica> {
    const { data } = await clienteHttp.get<Clinica>(rutas.miClinica, { signal });
    return data;
  },

  /** PATCH clinica: contacto, horario o guía (solo el administrador de la clínica). */
  async editarMiClinica(datos: CambiosMiClinica): Promise<Clinica> {
    const { data } = await clienteHttp.patch<Clinica>(rutas.miClinica, datos);
    return data;
  },

  async resumen({ signal }: Opciones = {}): Promise<ResumenRecepcion> {
    const { data } = await clienteHttp.get<ResumenRecepcion>(rutas.resumen, { signal });
    return data;
  },

  /** GET clinica/atenciones/pendientes: los que pidieron su atención hoy, por orden de llegada (?dni, pagina). */
  async pendientes(
    dni: string,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaAtenciones> {
    const { data } = await clienteHttp.get<PaginaAtenciones>(rutas.pendientes, {
      params: { pagina, por_pagina: porPagina, ...(dni ? { dni } : {}) },
      signal,
    });
    return data;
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
    filtros: FiltrosAtenciones,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaAtenciones> {
    const { data } = await clienteHttp.get<PaginaAtenciones>(rutas.atenciones, {
      params: parametros(filtros, pagina, porPagina),
      signal,
    });
    return data;
  },

  /** GET clinica/panel: Inicio del administrador de la clínica en los últimos `dias` días. */
  async panel(dias: DiasPanel, { signal }: Opciones = {}): Promise<PanelClinica> {
    const { data } = await clienteHttp.get<PanelClinica>(rutas.panel, { params: { dias }, signal });
    return data;
  },

  /** GET clinica/socios: un renglón por socio atendido (visitas y última visita). */
  async sociosAtendidos(
    filtros: FiltrosAtenciones,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaSociosAtendidos> {
    const { data } = await clienteHttp.get<PaginaSociosAtendidos>(rutas.socios, {
      params: parametros(filtros, pagina, porPagina),
      signal,
    });
    return data;
  },

  /** GET clinica/socios/<identificador>: las visitas de un socio a esta clínica (en el rango del filtro). */
  async visitas(
    identificador: string,
    filtros: FiltrosAtenciones,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<VisitasSocio> {
    const { data } = await clienteHttp.get<VisitasSocio>(rutas.socio(identificador), {
      params: parametros({ ...filtros, dni: "" }, pagina, porPagina),
      signal,
    });
    return data;
  },
};
