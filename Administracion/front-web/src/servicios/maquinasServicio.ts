import type {
  CatalogoMaquinas,
  EstadoMaquina,
  EventoHistorialMaquina,
  FiltrosMaquinas,
  Maquina,
  OpcionCatalogo,
  PaginaMaquinas,
  PeticionCrearMaquina,
  PeticionEditarMaquina,
  PeticionOpcion,
  ResumenMaquinas,
  TipoOpcion,
} from "@/tipos/maquinas";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.maquinas;
const TIEMPO_SUBIDA_MS = 60_000;

/**
 * Llamadas a la API de máquinas (HU-015). El back decide el alcance: un administrador de sede solo ve y
 * registra las de su sede; la administración general, las de todas. Devuelven los datos o lanzan un ErrorApi.
 */
export const maquinasServicio = {
  /** GET maquinas: una página (6, 12 o 24) con los filtros. */
  async listar(
    filtros: FiltrosMaquinas,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaMaquinas> {
    const params = Object.fromEntries(
      Object.entries({ ...filtros, pagina, por_pagina: porPagina }).filter(([, valor]) => valor !== ""),
    );
    const { data } = await clienteHttp.get<PaginaMaquinas>(rutas.lista, { params, signal });
    return data;
  },

  /** GET maquinas/resumen: tarjetas (total y % por estado) y las opciones de filtros y formulario. */
  async resumen(sede: string, { signal }: Opciones = {}): Promise<ResumenMaquinas> {
    const { data } = await clienteHttp.get<ResumenMaquinas>(rutas.resumen, {
      params: sede ? { sede } : undefined,
      signal,
    });
    return data;
  },

  async obtener(identificador: string, { signal }: Opciones = {}): Promise<Maquina> {
    const { data } = await clienteHttp.get<Maquina>(rutas.maquina(identificador), { signal });
    return data;
  },

  async crear(datos: PeticionCrearMaquina): Promise<Maquina> {
    const { data } = await clienteHttp.post<Maquina>(rutas.lista, datos);
    return data;
  },

  async editar(identificador: string, datos: PeticionEditarMaquina): Promise<Maquina> {
    const { data } = await clienteHttp.patch<Maquina>(rutas.maquina(identificador), datos);
    return data;
  },

  /** PATCH maquinas/<id>/estado: solo una operativa se ofrece al socio y a las rutinas. */
  async cambiarEstado(identificador: string, estado: EstadoMaquina): Promise<Maquina> {
    const { data } = await clienteHttp.patch<Maquina>(rutas.estado(identificador), { estado });
    return data;
  },

  /** DELETE maquinas/<id>: sale del inventario; su historial queda en la bitácora. */
  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.maquina(identificador));
  },

  async subirFoto(identificador: string, foto: File): Promise<Maquina> {
    const formulario = new FormData();
    formulario.append("foto", foto);
    const { data } = await clienteHttp.put<Maquina>(rutas.foto(identificador), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarFoto(identificador: string): Promise<Maquina> {
    const { data } = await clienteHttp.delete<Maquina>(rutas.foto(identificador));
    return data;
  },

  /** GET maquinas/<id>/qr: la imagen PNG del QR que el socio escanea en la máquina. */
  async qr(identificador: string, { signal }: Opciones = {}): Promise<Blob> {
    const { data } = await clienteHttp.get<Blob>(rutas.qr(identificador), { responseType: "blob", signal });
    return data;
  },

  async historial(identificador: string, { signal }: Opciones = {}): Promise<EventoHistorialMaquina[]> {
    const { data } = await clienteHttp.get<EventoHistorialMaquina[]>(rutas.historial(identificador), { signal });
    return data;
  },

  /** GET maquinas/catalogo: categorías y grupos musculares con cuántas máquinas usan cada uno. */
  async catalogo({ signal }: Opciones = {}): Promise<CatalogoMaquinas> {
    const { data } = await clienteHttp.get<CatalogoMaquinas>(rutas.catalogo, { signal });
    return data;
  },

  /** POST maquinas/catalogo: solo la administración general (el back responde 403 a los demás). */
  async crearOpcion(tipo: TipoOpcion, nombre: string, descripcion = ""): Promise<OpcionCatalogo> {
    const { data } = await clienteHttp.post<OpcionCatalogo>(rutas.catalogo, { tipo, nombre, descripcion });
    return data;
  },

  /** PATCH maquinas/catalogo/<id>: renombrar, cambiar la descripción o activar/desactivar. */
  async editarOpcion(identificador: string, datos: PeticionOpcion): Promise<OpcionCatalogo> {
    const { data } = await clienteHttp.patch<OpcionCatalogo>(rutas.opcion(identificador), datos);
    return data;
  },

  /** DELETE maquinas/catalogo/<id>: solo si ninguna máquina la usa (si no, 409: se desactiva). */
  async eliminarOpcion(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.opcion(identificador));
  },
};
