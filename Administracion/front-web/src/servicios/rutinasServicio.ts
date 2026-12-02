import type {
  Clasificacion,
  FiltrosRutinas,
  MaquinaParaEjercicio,
  PaginaRutinas,
  PerfilClasificacion,
  PedidoVideo,
  PeticionRutina,
  ResumenRutinas,
  Rutina,
} from "@/tipos/rutinas";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.rutinas;
const TIEMPO_SUBIDA_MS = 90_000;

/**
 * Llamadas a la API del catálogo de rutinas. Todo el personal del gimnasio ve las de todas las sedes; el back decide
 * quién cambia cada una. Devuelven los datos o lanzan un ErrorApi.
 */
export const rutinasServicio = {
  /** GET rutinas: una página con los filtros (destacadas primero); mias: solo las que subió la cuenta. */
  async listar(
    filtros: FiltrosRutinas & { mias?: boolean },
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaRutinas> {
    const params = Object.fromEntries(
      Object.entries({ ...filtros, pagina, por_pagina: porPagina }).filter(
        ([, valor]) => valor !== "" && valor !== false && valor !== undefined,
      ),
    );
    const { data } = await clienteHttp.get<PaginaRutinas>(rutas.lista, { params, signal });
    return data;
  },

  /** GET rutinas/resumen: totales, atajos de la barra de filtros y opciones del formulario. */
  async resumen({ signal }: Opciones = {}): Promise<ResumenRutinas> {
    const { data } = await clienteHttp.get<ResumenRutinas>(rutas.resumen, { signal });
    return data;
  },

  /** GET rutinas/maquinas: máquinas de la sede donde va la rutina (la del jefe de sede si no elige). */
  async maquinas(sede: string, { signal }: Opciones = {}): Promise<MaquinaParaEjercicio[]> {
    const { data } = await clienteHttp.get<MaquinaParaEjercicio[]>(rutas.maquinas, {
      params: sede ? { sede } : undefined,
      signal,
    });
    return data;
  },

  async obtener(identificador: string, { signal }: Opciones = {}): Promise<Rutina> {
    const { data } = await clienteHttp.get<Rutina>(rutas.rutina(identificador), { signal });
    return data;
  },

  async crear(datos: PeticionRutina): Promise<Rutina> {
    const { data } = await clienteHttp.post<Rutina>(rutas.lista, datos);
    return data;
  },

  /** PUT rutinas/<id>: se envía la rutina completa; los ejercicios con su clave conservan su foto, GIF o video. */
  async editar(identificador: string, datos: PeticionRutina): Promise<Rutina> {
    const { data } = await clienteHttp.put<Rutina>(rutas.rutina(identificador), datos);
    return data;
  },

  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.rutina(identificador));
  },

  /** PATCH rutinas/<id>/destacada: solo la gerencia general. */
  async destacar(identificador: string, destacada: boolean): Promise<Rutina> {
    const { data } = await clienteHttp.patch<Rutina>(rutas.destacada(identificador), { destacada });
    return data;
  },

  async subirMedio(identificador: string, clave: string, archivo: File): Promise<Rutina> {
    const formulario = new FormData();
    formulario.append("medio", archivo);
    const { data } = await clienteHttp.put<Rutina>(rutas.medio(identificador, clave), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarMedio(identificador: string, clave: string): Promise<Rutina> {
    const { data } = await clienteHttp.delete<Rutina>(rutas.medio(identificador, clave));
    return data;
  },

  /** POST …/medio/ia: pide el video a la IA (quién, indicaciones y si parte de la foto); llega al volver a consultar. */
  async generarMedio(identificador: string, clave: string, pedido: PedidoVideo): Promise<Rutina> {
    const { data } = await clienteHttp.post<Rutina>(rutas.medioIa(identificador, clave), pedido);
    return data;
  },

  /** PUT rutinas/<id>/portada: foto, GIF o video propio de la rutina (si no, se usa el del primer ejercicio). */
  async subirPortada(identificador: string, archivo: File): Promise<Rutina> {
    const formulario = new FormData();
    formulario.append("medio", archivo);
    const { data } = await clienteHttp.put<Rutina>(rutas.portada(identificador), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarPortada(identificador: string): Promise<Rutina> {
    const { data } = await clienteHttp.delete<Rutina>(rutas.portada(identificador));
    return data;
  },

  /** POST rutinas/<id>/portada/ia: video de portada con el nombre y objetivo de la rutina y su primer ejercicio. */
  async generarPortada(identificador: string, pedido: PedidoVideo): Promise<Rutina> {
    const { data } = await clienteHttp.post<Rutina>(rutas.portadaIa(identificador), pedido);
    return data;
  },

  /** GET (perfil de ejemplo) o POST (otro perfil) rutinas/clasificacion. */
  async clasificar(
    perfil: PerfilClasificacion | null,
    cantidad: number,
    { signal }: Opciones = {},
  ): Promise<Clasificacion> {
    const { data } = perfil
      ? await clienteHttp.post<Clasificacion>(
          rutas.clasificacion,
          { ...perfil, cantidad },
          { signal },
        )
      : await clienteHttp.get<Clasificacion>(rutas.clasificacion, { signal });
    return data;
  },
};
