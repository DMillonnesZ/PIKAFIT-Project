import type {
  MiembroPersonal,
  PeticionCrearPersonal,
  PeticionEditarPersonal,
  RespuestaReenvioActivacion,
} from "@/tipos/personal";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.personal;

/** Lo que necesita la pantalla de personal: lo cumplen el personal del gimnasio y los recepcionistas de la clínica. */
export interface GestorPersonal {
  listar(opciones?: Opciones): Promise<MiembroPersonal[]>;
  crear(datos: PeticionCrearPersonal): Promise<MiembroPersonal>;
  editar(identificador: string, datos: PeticionEditarPersonal): Promise<MiembroPersonal>;
  eliminar(identificador: string): Promise<void>;
  cambiarEstado(identificador: string, activo: boolean): Promise<MiembroPersonal>;
  reenviarActivacion(identificador: string): Promise<RespuestaReenvioActivacion>;
}

/** Llamadas a la API del personal (HU-005 y HU-007). Devuelven los datos listos o lanzan un ErrorApi. */
export const personalServicio: GestorPersonal = {
  /** GET personal: todo el personal, ordenado por apellidos. */
  async listar({ signal }: Opciones = {}): Promise<MiembroPersonal[]> {
    const { data } = await clienteHttp.get<MiembroPersonal[]>(rutas.lista, { signal });
    return data;
  },

  /** POST personal: crea la cuenta (pendiente de activación) y el back envía el código por correo. */
  async crear(datos: PeticionCrearPersonal): Promise<MiembroPersonal> {
    const { data } = await clienteHttp.post<MiembroPersonal>(rutas.lista, datos);
    return data;
  },

  /** PATCH personal/<id>: cambia datos o rol. */
  async editar(identificador: string, datos: PeticionEditarPersonal): Promise<MiembroPersonal> {
    const { data } = await clienteHttp.patch<MiembroPersonal>(rutas.miembro(identificador), datos);
    return data;
  },

  /** DELETE personal/<id>: la quita de la lista y le impide entrar; su historial se conserva en el back. */
  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.miembro(identificador));
  },

  /** PATCH personal/<id>/estado: activa o desactiva la cuenta (desactivar es temporal y se puede revertir). */
  async cambiarEstado(identificador: string, activo: boolean): Promise<MiembroPersonal> {
    const { data } = await clienteHttp.patch<MiembroPersonal>(rutas.estado(identificador), { activo });
    return data;
  },

  /** POST personal/<id>/codigo-activacion: nuevo código para una cuenta pendiente. */
  async reenviarActivacion(identificador: string): Promise<RespuestaReenvioActivacion> {
    const { data } = await clienteHttp.post<RespuestaReenvioActivacion>(rutas.codigoActivacion(identificador));
    return data;
  },
};
