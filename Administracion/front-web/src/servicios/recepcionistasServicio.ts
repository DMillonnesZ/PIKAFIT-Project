import type { MiembroPersonal, RespuestaReenvioActivacion } from "@/tipos/personal";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";
import type { GestorPersonal } from "./personalServicio";

const rutas = ENDPOINTS.recepcion;

/**
 * Recepcionistas de la clínica (solo su administrador). El rol y la clínica los pone el back: aquí solo van los
 * datos personales y el correo.
 */
export const recepcionistasServicio: GestorPersonal = {
  /** GET clinica/recepcionistas: los recepcionistas de su clínica. */
  async listar({ signal } = {}) {
    const { data } = await clienteHttp.get<MiembroPersonal[]>(rutas.recepcionistas, { signal });
    return data;
  },

  /** POST clinica/recepcionistas: crea la cuenta (pendiente) y el back envía el código por correo. */
  async crear({ nombres, apellidos, dni, correo }) {
    const { data } = await clienteHttp.post<MiembroPersonal>(rutas.recepcionistas, { nombres, apellidos, dni, correo });
    return data;
  },

  /** PATCH clinica/recepcionistas/<id>: nombres, apellidos o DNI. */
  async editar(identificador, { nombres, apellidos, dni }) {
    const { data } = await clienteHttp.patch<MiembroPersonal>(rutas.recepcionista(identificador), {
      nombres,
      apellidos,
      dni,
    });
    return data;
  },

  async eliminar(identificador) {
    await clienteHttp.delete(rutas.recepcionista(identificador));
  },

  async cambiarEstado(identificador, activo) {
    const { data } = await clienteHttp.patch<MiembroPersonal>(rutas.estadoRecepcionista(identificador), { activo });
    return data;
  },

  async reenviarActivacion(identificador) {
    const { data } = await clienteHttp.post<RespuestaReenvioActivacion>(rutas.codigoRecepcionista(identificador));
    return data;
  },
};
