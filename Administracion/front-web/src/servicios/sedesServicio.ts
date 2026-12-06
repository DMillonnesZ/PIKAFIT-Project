import type { DatosSede, Departamento, PeticionEditarSede, Sede } from "@/tipos/sedes";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.sedes;
// El catálogo de ubigeo no cambia: se pide una vez por sesión del navegador
let ubigeo: Promise<Departamento[]> | null = null;
/** Una foto pesada en una conexión lenta tarda más que una petición normal. */
const TIEMPO_SUBIDA_MS = 60_000;

/** Llamadas a la API de sedes (HU-010). Devuelven los datos listos o lanzan un ErrorApi. */
export const sedesServicio = {
  /** GET sedes: todas (la principal primero); un administrador de sede recibe solo la suya. */
  async listar({ signal }: Opciones = {}): Promise<Sede[]> {
    const { data } = await clienteHttp.get<Sede[]>(rutas.lista, { signal });
    return data;
  },

  /** POST sedes: la registra activa; la primera queda como principal. */
  async crear(datos: DatosSede): Promise<Sede> {
    const { data } = await clienteHttp.post<Sede>(rutas.lista, datos);
    return data;
  },

  /** PATCH sedes/<id>: cambia solo los datos enviados. */
  async editar(identificador: string, datos: PeticionEditarSede): Promise<Sede> {
    const { data } = await clienteHttp.patch<Sede>(rutas.sede(identificador), datos);
    return data;
  },

  /** PATCH sedes/<id>/estado: la activa o desactiva (la principal y las que tienen administradores no se desactivan). */
  async cambiarEstado(identificador: string, activa: boolean): Promise<Sede> {
    const { data } = await clienteHttp.patch<Sede>(rutas.estado(identificador), { activa });
    return data;
  },

  /** POST sedes/<id>/principal: la marca como principal y la anterior deja de serlo. */
  async establecerPrincipal(identificador: string): Promise<Sede> {
    const { data } = await clienteHttp.post<Sede>(rutas.principal(identificador));
    return data;
  },

  /** DELETE sedes/<id>: la quita de la lista (registro por error); su historial se conserva en el back. */
  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.sede(identificador));
  },

  /** PUT sedes/<id>/foto: sube o reemplaza la foto (el back la valida, la reduce y la guarda en WebP). */
  async subirFoto(identificador: string, foto: File): Promise<Sede> {
    const formulario = new FormData();
    formulario.append("foto", foto);
    const { data } = await clienteHttp.put<Sede>(rutas.foto(identificador), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  /** GET ubigeo: departamentos, provincias y distritos del Perú para las listas de la dirección. */
  ubigeo(): Promise<Departamento[]> {
    ubigeo ??= clienteHttp
      .get<Departamento[]>(rutas.ubigeo)
      .then(({ data }) => data)
      .catch((error: unknown) => {
        ubigeo = null; // falló: el siguiente intento lo vuelve a pedir
        throw error;
      });
    return ubigeo;
  },

  /** DELETE sedes/<id>/foto: quita la foto. */
  async quitarFoto(identificador: string): Promise<Sede> {
    const { data } = await clienteHttp.delete<Sede>(rutas.foto(identificador));
    return data;
  },
};
