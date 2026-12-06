import type {
  DetalleSocio,
  FiltrosSocios,
  PaginaSocios,
  PeticionCrearSocio,
  PeticionEditarSocio,
  PeticionRenovar,
  TarjetasSocios,
} from "@/tipos/socios";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.socios;

/** Solo los filtros con valor: el back filtra, busca y pagina. */
function parametros(filtros: Partial<FiltrosSocios>, extra: Record<string, string | number> = {}) {
  const lista = Object.entries({ ...filtros, ...extra }).filter(([, valor]) => valor !== "" && valor !== undefined);
  return Object.fromEntries(lista);
}

/** Llamadas a la API de socios y membresías (HU-057). Devuelven los datos listos o lanzan un ErrorApi. */
export const sociosServicio = {
  /** GET socios: una página (10, 20 o 50) con los filtros; el back aplica el alcance por sede. */
  async listar(
    filtros: FiltrosSocios,
    pagina: number,
    porPagina: number,
    { signal }: Opciones = {},
  ): Promise<PaginaSocios> {
    const { data } = await clienteHttp.get<PaginaSocios>(rutas.lista, {
      params: parametros(filtros, { pagina, por_pagina: porPagina }),
      signal,
    });
    return data;
  },

  /** GET socios/resumen: tarjetas de la cabecera (de una sede si se indica). */
  async resumen(sede: string, { signal }: Opciones = {}): Promise<TarjetasSocios> {
    const { data } = await clienteHttp.get<TarjetasSocios>(rutas.resumen, { params: parametros({ sede }), signal });
    return data;
  },

  async obtener(identificador: string, { signal }: Opciones = {}): Promise<DetalleSocio> {
    const { data } = await clienteHttp.get<DetalleSocio>(rutas.socio(identificador), { signal });
    return data;
  },

  /** POST socios: alta con su membresía. 409 SOCIO_RENOVABLE si el DNI o el correo es de un socio vencido. */
  async crear(datos: PeticionCrearSocio): Promise<DetalleSocio> {
    const { data } = await clienteHttp.post<DetalleSocio>(rutas.lista, datos);
    return data;
  },

  async editar(identificador: string, datos: PeticionEditarSocio): Promise<DetalleSocio> {
    const { data } = await clienteHttp.patch<DetalleSocio>(rutas.socio(identificador), datos);
    return data;
  },

  async cambiarEstado(identificador: string, activo: boolean): Promise<DetalleSocio> {
    const { data } = await clienteHttp.patch<DetalleSocio>(rutas.estado(identificador), { activo });
    return data;
  },

  /** POST socios/<id>/codigo-activacion: le envía al correo un código nuevo para activar su cuenta. */
  async reenviarCodigo(identificador: string): Promise<DetalleSocio> {
    const { data } = await clienteHttp.post<DetalleSocio>(rutas.codigoActivacion(identificador));
    return data;
  },

  /** POST socios/<id>/membresias: registra la nueva membresía (empieza después de la actual). */
  async renovar(identificador: string, datos: PeticionRenovar): Promise<DetalleSocio> {
    const { data } = await clienteHttp.post<DetalleSocio>(rutas.membresias(identificador), datos);
    return data;
  },
};
