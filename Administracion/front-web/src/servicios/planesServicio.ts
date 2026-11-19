import type {
  DatosPlan,
  DetallePlan,
  EventoHistorialPlan,
  FiltrosPlanes,
  PaginaSuscripciones,
  PeticionEditarPlan,
  Plan,
  ResumenPlanes,
} from "@/tipos/planes";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.planes;
const TIEMPO_SUBIDA_MS = 60_000;

/** Llamadas a la API del catálogo de planes (HU-057). Devuelven los datos listos o lanzan un ErrorApi. */
export const planesServicio = {
  /** GET planes: activos primero; el back filtra por búsqueda, estado y tipo. Lo consulta todo administrador. */
  async listar(filtros: Partial<FiltrosPlanes> = {}, { signal }: Opciones = {}): Promise<Plan[]> {
    const params = Object.fromEntries(Object.entries(filtros).filter(([, valor]) => valor));
    const { data } = await clienteHttp.get<Plan[]>(rutas.lista, { params, signal });
    return data;
  },

  /** GET planes/resumen: tarjetas de la pantalla y los tipos de plan para el filtro. */
  async resumen({ signal }: Opciones = {}): Promise<ResumenPlanes> {
    const { data } = await clienteHttp.get<ResumenPlanes>(rutas.resumen, { signal });
    return data;
  },

  /** GET planes/<id>: el plan con sus números y sus últimas suscripciones. */
  async obtener(identificador: string, { signal }: Opciones = {}): Promise<DetallePlan> {
    const { data } = await clienteHttp.get<DetallePlan>(rutas.plan(identificador), { signal });
    return data;
  },

  async crear(datos: DatosPlan): Promise<DetallePlan> {
    const { data } = await clienteHttp.post<DetallePlan>(rutas.lista, datos);
    return data;
  },

  /** PATCH planes/<id>: el precio y la duración nuevos rigen solo para las membresías que se registren después. */
  async editar(identificador: string, datos: PeticionEditarPlan): Promise<DetallePlan> {
    const { data } = await clienteHttp.patch<DetallePlan>(rutas.plan(identificador), datos);
    return data;
  },

  /** PATCH planes/<id>/estado: un plan inactivo no se ofrece para membresías nuevas. */
  async cambiarEstado(identificador: string, activo: boolean): Promise<DetallePlan> {
    const { data } = await clienteHttp.patch<DetallePlan>(rutas.estado(identificador), { activo });
    return data;
  },

  /** DELETE planes/<id>: solo si no tiene membresías (si las tiene, el back responde 409). */
  async eliminar(identificador: string): Promise<void> {
    await clienteHttp.delete(rutas.plan(identificador));
  },

  async subirFoto(identificador: string, foto: File): Promise<DetallePlan> {
    const formulario = new FormData();
    formulario.append("foto", foto);
    const { data } = await clienteHttp.put<DetallePlan>(rutas.foto(identificador), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarFoto(identificador: string): Promise<DetallePlan> {
    const { data } = await clienteHttp.delete<DetallePlan>(rutas.foto(identificador));
    return data;
  },

  /** PUT planes/<id>/icono: el icono de la tarjeta (PNG o WebP; el back conserva la transparencia). */
  async subirIcono(identificador: string, icono: File): Promise<DetallePlan> {
    const formulario = new FormData();
    formulario.append("icono", icono);
    const { data } = await clienteHttp.put<DetallePlan>(rutas.icono(identificador), formulario, {
      timeout: TIEMPO_SUBIDA_MS,
    });
    return data;
  },

  async quitarIcono(identificador: string): Promise<DetallePlan> {
    const { data } = await clienteHttp.delete<DetallePlan>(rutas.icono(identificador));
    return data;
  },

  /** GET planes/<id>/suscripciones: página de 10 membresías del plan, de la más reciente. */
  async suscripciones(identificador: string, pagina: number, { signal }: Opciones = {}): Promise<PaginaSuscripciones> {
    const { data } = await clienteHttp.get<PaginaSuscripciones>(rutas.suscripciones(identificador), {
      params: { pagina },
      signal,
    });
    return data;
  },

  /** GET planes/<id>/historial: cambios del plan (solo la administración general). */
  async historial(identificador: string, { signal }: Opciones = {}): Promise<EventoHistorialPlan[]> {
    const { data } = await clienteHttp.get<EventoHistorialPlan[]>(rutas.historial(identificador), { signal });
    return data;
  },
};
