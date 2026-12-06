import type {
  DatosReporte,
  FiltroRango,
  FiltrosActividad,
  FiltrosAsistencias,
  FormatoReporte,
  OpcionesReportes,
  PaginaDescargas,
  ReporteGenerado,
  TipoReporte,
} from "@/tipos/reportes";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.reportes;
const TIEMPO_GENERACION_MS = 90_000; // un año de ventas en PDF puede tardar

/** Filtros propios de una pestaña (Asistencias y Actividad); los vacíos no se mandan. */
export type FiltrosExtra = Partial<FiltrosAsistencias & FiltrosActividad>;

function parametrosRango({ rango, desde, hasta }: FiltroRango, sede: string, extra: FiltrosExtra = {}) {
  return {
    rango,
    ...(rango === "personalizado" ? { desde, hasta } : {}),
    ...(sede ? { sede } : {}),
    ...Object.fromEntries(Object.entries(extra).filter(([, valor]) => valor)),
  };
}

/**
 * Llamadas a la API de reportes. El back calcula todo (con el alcance de la cuenta) y arma los archivos; aquí solo se
 * piden y se guardan. Devuelven los datos o lanzan un ErrorApi.
 */
export const reportesServicio = {
  async opciones({ signal }: Opciones = {}): Promise<OpcionesReportes> {
    const { data } = await clienteHttp.get<OpcionesReportes>(rutas.opciones, { signal });
    return data;
  },

  /** GET reportes/<tipo>: tarjetas, gráficas y la tabla (paginada) de la pestaña. */
  async datos(
    tipo: TipoReporte,
    rango: FiltroRango,
    sede: string,
    pagina: number,
    porPagina: number,
    extra: FiltrosExtra = {},
    { signal }: Opciones = {},
  ): Promise<DatosReporte> {
    const { data } = await clienteHttp.get<DatosReporte>(rutas.datos(tipo), {
      params: { ...parametrosRango(rango, sede, extra), pagina, por_pagina: porPagina },
      signal,
    });
    return data;
  },

  /** POST reportes/descargas: el back arma el Excel o el PDF y guarda una copia. */
  async generar(
    tipo: TipoReporte,
    formato: FormatoReporte,
    rango: FiltroRango,
    sede: string,
    extra: FiltrosExtra = {},
  ): Promise<ReporteGenerado> {
    const { data } = await clienteHttp.post<ReporteGenerado>(
      rutas.descargas,
      { tipo, formato, ...parametrosRango(rango, sede, extra) },
      { timeout: TIEMPO_GENERACION_MS },
    );
    return data;
  },

  async descargas(pagina: number, porPagina: number, { signal }: Opciones = {}): Promise<PaginaDescargas> {
    const { data } = await clienteHttp.get<PaginaDescargas>(rutas.descargas, {
      params: { pagina, por_pagina: porPagina },
      signal,
    });
    return data;
  },

  /** El archivo de un reporte generado (con la sesión: tiene datos personales). */
  async archivo(identificador: string): Promise<Blob> {
    const { data } = await clienteHttp.get<Blob>(rutas.archivo(identificador), {
      responseType: "blob",
      timeout: TIEMPO_GENERACION_MS,
    });
    return data;
  },
};
