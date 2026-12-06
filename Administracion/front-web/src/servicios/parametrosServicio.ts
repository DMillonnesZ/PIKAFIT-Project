import type { Parametro, PeticionGuardarParametros } from "@/tipos/parametros";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

/** Permite cancelar la petición (AbortController) si el componente se desmonta. */
interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.parametros;

/** Llamadas a la API de parámetros del sistema (HU-060). Devuelven los datos listos o lanzan un ErrorApi. */
export const parametrosServicio = {
  /** GET parametros: todos los parámetros con su valor vigente, en el orden de sus grupos. */
  async listar({ signal }: Opciones = {}): Promise<Parametro[]> {
    const { data } = await clienteHttp.get<Parametro[]>(rutas.lista, { signal });
    return data;
  },

  /** PATCH parametros: guarda los valores de una sección (todo o nada) y devuelve la lista actualizada. */
  async guardar(valores: Record<string, number>): Promise<Parametro[]> {
    const cuerpo: PeticionGuardarParametros = { valores };
    const { data } = await clienteHttp.patch<Parametro[]>(rutas.lista, cuerpo);
    return data;
  },
};
