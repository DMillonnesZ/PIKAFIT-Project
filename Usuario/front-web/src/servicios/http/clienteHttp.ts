import axios, { type InternalAxiosRequestConfig } from "axios";
import { API_URL } from "@/config/env";
import { mensajeDe } from "@/constantes/mensajes";
import type { PeticionRenovacion, RespuestaSesion } from "@/tipos/autenticacion";
import { almacenTokens } from "./almacenTokens";
import { ENDPOINTS } from "./endpoints";
import { ErrorApi } from "./ErrorApi";

// Opciones propias que los servicios pueden pasar a cada petición
declare module "axios" {
  interface AxiosRequestConfig {
    /** Ruta pública: no envía el token ni intenta renovar la sesión ante un 401. */
    publica?: boolean;
    /** Marca interna: la petición ya se repitió una vez después de renovar el token. */
    reintentada?: boolean;
  }
}

export const clienteHttp = axios.create({
  baseURL: `${API_URL.replace(/\/+$/, "")}/api/v1`,
  timeout: 15_000,
  headers: { Accept: "application/json" },
});

/** Una petición cancelada con AbortController no es un error que se deba mostrar. */
export function esCancelacion(error: unknown): boolean {
  return axios.isCancel(error);
}

// Aviso de sesión vencida: el contexto de sesión se suscribe para mandar al login
type Oyente = () => void;
const oyentesSesionVencida = new Set<Oyente>();

export function alVencerSesion(oyente: Oyente): () => void {
  oyentesSesionVencida.add(oyente);
  return () => {
    oyentesSesionVencida.delete(oyente);
  };
}

// Aviso de chequeo pendiente: sus resultados vencieron (o los borró) mientras usaba el espacio del socio. El contexto
// de sesión se suscribe para volver a pedir sus pendientes, y la ruta del espacio lo lleva a las clínicas
const oyentesChequeoPendiente = new Set<Oyente>();

export function alPerderChequeo(oyente: Oyente): () => void {
  oyentesChequeoPendiente.add(oyente);
  return () => {
    oyentesChequeoPendiente.delete(oyente);
  };
}

// 1. Petición: adjunta el token de acceso a las rutas protegidas
clienteHttp.interceptors.request.use((config) => {
  const token = almacenTokens.obtenerAcceso();
  if (token && !config.publica) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Una sola renovación a la vez: si 3 peticiones reciben 401 juntas, las 3 esperan la misma
let renovacionEnCurso: Promise<string> | null = null;

/**
 * Pide un token de acceso nuevo con el de renovación. Si ya hay una renovación en curso,
 * devuelve esa misma: nunca se piden dos a la vez.
 */
export function renovarTokenAcceso(): Promise<string> {
  renovacionEnCurso ??= renovarAcceso().finally(() => {
    renovacionEnCurso = null;
  });
  return renovacionEnCurso;
}

async function renovarAcceso(): Promise<string> {
  const cuerpo: PeticionRenovacion = { token_renovacion: almacenTokens.obtenerRenovacion() ?? "" };
  const { data } = await clienteHttp.post<RespuestaSesion>(ENDPOINTS.autenticacion.renovacion, cuerpo, {
    publica: true,
  });
  // El token de renovación cambia en cada uso: se guardan los dos
  almacenTokens.guardarSesion(data.token_acceso, data.token_renovacion);
  return data.token_acceso;
}

function puedeRenovar(error: unknown, config: InternalAxiosRequestConfig): boolean {
  return (
    axios.isAxiosError(error) &&
    error.response?.status === 401 &&
    !config.publica &&
    !config.reintentada &&
    almacenTokens.obtenerRenovacion() !== null
  );
}

// 2. Respuesta: ante un 401 renueva el token y repite la petición; todo otro error sale como ErrorApi (y un 403
// CHEQUEO_PENDIENTE avisa al contexto de sesión)
clienteHttp.interceptors.response.use(
  (respuesta) => respuesta,
  async (error: unknown) => {
    if (axios.isCancel(error)) throw error;

    const original = axios.isAxiosError(error) ? error.config : undefined;
    if (!original || !puedeRenovar(error, original)) {
      const fallo = ErrorApi.desde(error);
      if (fallo.codigo === "CHEQUEO_PENDIENTE") oyentesChequeoPendiente.forEach((oyente) => oyente());
      throw fallo;
    }

    original.reintentada = true;
    let token: string;
    try {
      token = await renovarTokenAcceso();
    } catch (errorRenovacion) {
      const fallo = ErrorApi.desde(errorRenovacion);
      // Sin red o con el servidor caído la sesión puede seguir siendo válida: no se cierra
      if (fallo.sinRespuesta || fallo.deServidor) throw fallo;

      almacenTokens.limpiar();
      oyentesSesionVencida.forEach((oyente) => oyente());
      throw new ErrorApi({
        status: 401,
        codigo: "SESION_INVALIDA",
        mensaje: mensajeDe("SESION_INVALIDA"),
      });
    }

    // Se repite fuera del try: si la repetición falla, es su propio error y no cierra la sesión
    original.headers.Authorization = `Bearer ${token}`;
    return clienteHttp(original);
  },
);