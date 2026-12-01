import type { Atencion, ClinicasCercanas, ComoLlegar, DetalleClinica } from "@/tipos/clinicas";
import { clienteHttp } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

interface Opciones {
  signal?: AbortSignal;
}

/** Ubicación del socio; sin ella el back mide desde su sede. */
export interface Punto {
  latitud: number;
  longitud: number;
}

/** Lo que el socio escribió en el buscador y si quiere solo las que atienden ahora (el back filtra). */
export interface FiltrosClinicas {
  buscar: string;
  conServicio: boolean;
}

const rutas = ENDPOINTS.clinicas;

function ubicacion(punto: Punto | null) {
  return punto ? { latitud: punto.latitud, longitud: punto.longitud } : undefined;
}

/** Clínicas afiliadas y la atención en ellas. Devuelve los datos listos o lanza un ErrorApi. */
export const clinicasServicio = {
  /** GET clinicas/cercanas: de la más cercana a la más lejana, solo las que coinciden con los filtros. */
  async cercanas(
    punto: Punto | null,
    { buscar, conServicio }: FiltrosClinicas,
    { signal }: Opciones = {},
  ): Promise<ClinicasCercanas> {
    const params = {
      ...ubicacion(punto),
      buscar: buscar.trim() || undefined,
      con_servicio: conServicio || undefined,
    };
    const { data } = await clienteHttp.get<ClinicasCercanas>(rutas.cercanas, { params, signal });
    return data;
  },

  /** GET clinicas/{id}: horario, guía del chequeo y distancia. */
  async detalle(identificador: string, punto: Punto | null, { signal }: Opciones = {}): Promise<DetalleClinica> {
    const { data } = await clienteHttp.get<DetalleClinica>(rutas.detalle(identificador), {
      params: ubicacion(punto),
      signal,
    });
    return data;
  },

  /** GET clinicas/{id}/ruta: en auto, transporte público y a pie. */
  async comoLlegar(identificador: string, punto: Punto | null, { signal }: Opciones = {}): Promise<ComoLlegar> {
    const { data } = await clienteHttp.get<ComoLlegar>(rutas.ruta(identificador), {
      params: ubicacion(punto),
      signal,
    });
    return data;
  },

  /** POST clinicas/{id}/atencion: vale hasta el fin del día y reemplaza la que tuviera pendiente. */
  async pedirAtencion(identificador: string): Promise<Atencion> {
    const { data } = await clienteHttp.post<Atencion>(rutas.pedirAtencion(identificador));
    return data;
  },

  /**
   * GET atencion: la pendiente de hoy, o null si no tiene (204). Con la ubicación, el back dice si ya llegó a la
   * clínica (en_la_clinica).
   */
  async atencionActual(punto: Punto | null = null, { signal }: Opciones = {}): Promise<Atencion | null> {
    const respuesta = await clienteHttp.get<Atencion | "">(ENDPOINTS.atencion.actual, {
      params: ubicacion(punto),
      signal,
    });
    return respuesta.status === 204 || !respuesta.data ? null : respuesta.data;
  },

  /** POST atencion/escaneo: el texto del QR que muestra la recepción; registra la atención. */
  async escanearQr(qr: string): Promise<Atencion> {
    const { data } = await clienteHttp.post<Atencion>(ENDPOINTS.atencion.escaneo, { qr });
    return data;
  },

  /** DELETE atencion. */
  async cancelarAtencion(): Promise<void> {
    await clienteHttp.delete(ENDPOINTS.atencion.actual);
  },
};
