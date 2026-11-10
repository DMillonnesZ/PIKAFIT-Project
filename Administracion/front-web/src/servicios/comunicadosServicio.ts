import type {
  Comunicado,
  EventoComunicado,
  FiltrosComunicados,
  PaginaComunicados,
  PeticionComunicado,
  ResumenComunicados,
} from "@/tipos/comunicados";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.comunicados;
const TIEMPO_SUBIDA_MS = 60_000;

/**
 * Llamadas a la API de comunicados. El back decide el alcance (cada administrador de sede, en la suya), calcula el
 * estado con las fechas y valida todo. Devuelven los datos o lanzan un ErrorApi.
 */
export const comunicadosServicio = {
  /** GET comunicados: una página (10, 20 o 50) con los filtros. */
  async listar(
    filtros: FiltrosComunicados,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaComunicados> {
    const params = Object.fromEntries(
      Object.entries({ ...filtros, pagina, por_pagina: porPagina }).filter(([, valor]) => valor !== ""),
    );
    const { data } = await clienteHttp.get<PaginaComunicados>(rutas.lista, { params, signal });
    return data;
  },

  /** GET comunicados/resumen: tarjetas, última actividad y opciones de filtros y formulario. */
  async resumen(sede: string, { signal }: Opciones = {}): Promise<ResumenComunicados> {
    const { data } = await clienteHttp.get<ResumenComunicados>(rutas.resumen, {
      params: sede ? { sede } : undefined,
      signal,
    });
    return data;
  },

  async obtener(identificador: string, { signal }: Opciones = {}): Promise<Comunicado> {
    const { data } = await clienteHttp.get<Comunicado>(rutas.comunicado(identificador), { signal });
    return data;
  },

  /** POST comunicados: "accion" publica, programa o guarda como borrador. */
  async crear(datos: PeticionComunicado): Promise<Comunicado> {
    const { data } = await clienteHttp.post<Comunicado>(rutas.lista, datos);
    return data;
  },

  async editar(identificador: string, datos: PeticionComunicado): Promise<Comunicado> {
    const { data } = await clienteHttp.patch<Comunicado>(rutas.comunicado(identificador), datos);
    return data;
  },

  async publicar(identificador: string): Promise<Comunicado> {
    const { data } = await clienteHttp.post<Comunicado>(rutas.accion(identificador, "publicar"));
    return data;
  },

  async archivar(identificador: string): Promise<Comunicado> {
    const { data } = await clienteHttp.post<Comunicado>(rutas.accion(identificador, "archivar"));
    return data;
  },

  async duplicar(identificador: string): Promise<Comunicado> {
    const { data } = await clienteHttp.post<Comunicado>(rutas.accion(identificador, "duplicar"));
    return data;
  },

  /** DELETE comunicados/<id>: solo borradores y programados (lo publicado se archiva). */
  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.comunicado(identificador));
  },

  async subirFoto(identificador: string, foto: File): Promise<Comunicado> {
    const formulario = new FormData();
    formulario.append("foto", foto);
    const { data } = await clienteHttp.put<Comunicado>(rutas.accion(identificador, "foto"), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarFoto(identificador: string): Promise<Comunicado> {
    const { data } = await clienteHttp.delete<Comunicado>(rutas.accion(identificador, "foto"));
    return data;
  },

  async historial(identificador: string, { signal }: Opciones = {}): Promise<EventoComunicado[]> {
    const { data } = await clienteHttp.get<EventoComunicado[]>(rutas.accion(identificador, "historial"), {
      signal,
    });
    return data;
  },
};
