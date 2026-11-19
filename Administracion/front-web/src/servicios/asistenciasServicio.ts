import type { FiltrosMovimientos, PaginaAsistencias, PaginaMovimientos, RegistroAsistencia } from "@/tipos/asistencias";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.asistencias;

/** Llamadas a la API de asistencias. El back valida el pase, el estado del socio y si es ingreso o salida. */
export const asistenciasServicio = {
  /** POST asistencias: el texto del pase que leyó el escáner y la sede del escáner (la de sede manda la suya). */
  async registrar(qr: string, sede: string): Promise<RegistroAsistencia> {
    const { data } = await clienteHttp.post<RegistroAsistencia>(rutas.lista, { qr, ...(sede ? { sede } : {}) });
    return data;
  },

  /** POST asistencias con el DNI: cuando el socio no puede mostrar su pase. */
  async registrarPorDni(dni: string, sede: string): Promise<RegistroAsistencia> {
    const { data } = await clienteHttp.post<RegistroAsistencia>(rutas.lista, { dni, ...(sede ? { sede } : {}) });
    return data;
  },

  /** GET asistencias/movimientos: ingresos y salidas del rango, del más reciente al más antiguo. */
  async movimientos(
    { rango, sede, tipo, busqueda }: FiltrosMovimientos,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaMovimientos> {
    const { data } = await clienteHttp.get<PaginaMovimientos>(rutas.movimientos, {
      params: {
        rango: rango.rango,
        ...(rango.rango === "personalizado" ? { desde: rango.desde, hasta: rango.hasta } : {}),
        ...(sede ? { sede } : {}),
        ...(tipo ? { tipo } : {}),
        ...(busqueda.trim() ? { busqueda: busqueda.trim() } : {}),
        pagina,
        por_pagina: porPagina,
      },
      signal,
    });
    return data;
  },

  /** GET socios/<id>/asistencias: historial del socio, de la más reciente a la más antigua. */
  async deSocio(
    identificador: string,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaAsistencias> {
    const { data } = await clienteHttp.get<PaginaAsistencias>(rutas.deSocio(identificador), {
      params: { pagina, por_pagina: porPagina },
      signal,
    });
    return data;
  },
};
