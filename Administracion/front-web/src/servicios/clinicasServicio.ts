import type { Clinica, DatosClinica, EventoHistorial, PeticionEditarClinica } from "@/tipos/clinicas";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.clinicas;
const TIEMPO_SUBIDA_MS = 60_000;

/** Llamadas a la API de clínicas afiliadas (HU-010). Devuelven los datos listos o lanzan un ErrorApi. */
export const clinicasServicio = {
  /** GET clinicas: todas (activas e inactivas), por nombre. */
  async listar({ signal }: Opciones = {}): Promise<Clinica[]> {
    const { data } = await clienteHttp.get<Clinica[]>(rutas.lista, { signal });
    return data;
  },

  async crear(datos: DatosClinica): Promise<Clinica> {
    const { data } = await clienteHttp.post<Clinica>(rutas.lista, datos);
    return data;
  },

  /** PATCH clinicas/<id>: cambia solo lo enviado (datos, horario o guía). */
  async editar(identificador: string, datos: PeticionEditarClinica): Promise<Clinica> {
    const { data } = await clienteHttp.patch<Clinica>(rutas.clinica(identificador), datos);
    return data;
  },

  /** PATCH clinicas/<id>/estado: una clínica con personal asignado no se desactiva. */
  async cambiarEstado(identificador: string, activa: boolean): Promise<Clinica> {
    const { data } = await clienteHttp.patch<Clinica>(rutas.estado(identificador), { activa });
    return data;
  },

  /** DELETE clinicas/<id>: la quita de la lista (registro por error); su historial se conserva. */
  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.clinica(identificador));
  },

  async subirFoto(identificador: string, foto: File): Promise<Clinica> {
    const formulario = new FormData();
    formulario.append("foto", foto);
    const { data } = await clienteHttp.put<Clinica>(rutas.foto(identificador), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarFoto(identificador: string): Promise<Clinica> {
    const { data } = await clienteHttp.delete<Clinica>(rutas.foto(identificador));
    return data;
  },

  /** GET clinicas/<id>/historial: cambios de la clínica (solo la administración general). */
  async historial(identificador: string, { signal }: Opciones = {}): Promise<EventoHistorial[]> {
    const { data } = await clienteHttp.get<EventoHistorial[]>(rutas.historial(identificador), { signal });
    return data;
  },
};
