import type {
  PeticionActivacion,
  PeticionCodigo,
  PeticionCorreo,
  PeticionGoogle,
  PeticionInicioSesion,
  PeticionNuevaContrasena,
  RespuestaAutorizacion,
  RespuestaMensaje,
  RespuestaSesion,
  Socio,
} from "@/tipos/autenticacion";
import { almacenTokens } from "./http/almacenTokens";
import { clienteHttp, renovarTokenAcceso } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

/** Permite cancelar la petición (AbortController) si el componente se desmonta. */
interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.autenticacion;

/** Guarda los tokens de una sesión recién abierta y devuelve al socio. */
function abrir(sesion: RespuestaSesion): Socio {
  almacenTokens.guardarSesion(sesion.token_acceso, sesion.token_renovacion);
  return sesion.socio;
}

/**
 * Llamadas a la API de cuenta del socio. Cada función devuelve los datos ya listos
 * o lanza un ErrorApi; las páginas nunca tocan axios ni las URL.
 */
export const autenticacionServicio = {
  /** ¿Hay una sesión que se pueda recuperar al recargar la página? */
  haySesionGuardada(): boolean {
    return almacenTokens.obtenerRenovacion() !== null;
  },

  /** Borra los tokens locales sin llamar al back (sesión que no se pudo recuperar). */
  olvidarSesion(): void {
    almacenTokens.limpiar();
  },

  /** POST auth/sesion: correo y contraseña. */
  async iniciarSesion(datos: PeticionInicioSesion, { signal }: Opciones = {}): Promise<Socio> {
    const { data } = await clienteHttp.post<RespuestaSesion>(rutas.sesion, datos, { publica: true, signal });
    return abrir(data);
  },

  /** POST auth/sesion/google: el token que entrega Google (solo cuentas ya activadas). */
  async iniciarConGoogle(datos: PeticionGoogle, { signal }: Opciones = {}): Promise<Socio> {
    const { data } = await clienteHttp.post<RespuestaSesion>(rutas.google, datos, { publica: true, signal });
    return abrir(data);
  },

  /**
   * GET sesion: quién es y qué le falta hacer.
   * Al recargar la página el token de acceso (en memoria) ya no existe: se renueva PRIMERO con el
   * de renovación, en vez de enviar una consulta que de antemano se sabe que dará 401.
   */
  async obtenerSesion({ signal }: Opciones = {}): Promise<Socio> {
    if (!almacenTokens.obtenerAcceso() && almacenTokens.obtenerRenovacion()) {
      await renovarTokenAcceso();
    }
    const { data } = await clienteHttp.get<Socio>(ENDPOINTS.sesion.estado, { signal });
    return data;
  },

  /** POST auth/sesion/cierre: cierra la sesión en este dispositivo y, pase lo que pase, borra los tokens. */
  async cerrarSesion(): Promise<void> {
    const token = almacenTokens.obtenerRenovacion();
    try {
      if (token) await clienteHttp.post(rutas.cierre, { token_renovacion: token }, { publica: true });
    } finally {
      almacenTokens.limpiar();
    }
  },

  /** Activación, paso 1: el código del correo de bienvenida → autorización para crear la contraseña. */
  async verificarActivacion(datos: PeticionCodigo, { signal }: Opciones = {}): Promise<RespuestaAutorizacion> {
    const { data } = await clienteHttp.post<RespuestaAutorizacion>(rutas.activacionVerificacion, datos, {
      publica: true,
      signal,
    });
    return data;
  },

  /** Activación, paso 2: crea la contraseña, acepta los términos y abre la sesión. */
  async activar(datos: PeticionActivacion, { signal }: Opciones = {}): Promise<Socio> {
    const { data } = await clienteHttp.post<RespuestaSesion>(rutas.activacion, datos, { publica: true, signal });
    return abrir(data);
  },

  /** Recuperación, paso 1: pide el código (la respuesta es la misma exista o no el correo). */
  async solicitarRecuperacion(datos: PeticionCorreo, { signal }: Opciones = {}): Promise<RespuestaMensaje> {
    const { data } = await clienteHttp.post<RespuestaMensaje>(rutas.recuperacion, datos, { publica: true, signal });
    return data;
  },

  /** Recuperación, paso 2: el código → autorización para cambiar la contraseña. */
  async verificarRecuperacion(datos: PeticionCodigo, { signal }: Opciones = {}): Promise<RespuestaAutorizacion> {
    const { data } = await clienteHttp.post<RespuestaAutorizacion>(rutas.recuperacionVerificacion, datos, {
      publica: true,
      signal,
    });
    return data;
  },

  /** Recuperación, paso 3: la nueva contraseña (204, sin cuerpo; cierra todas las sesiones). */
  async cambiarContrasena(datos: PeticionNuevaContrasena, { signal }: Opciones = {}): Promise<void> {
    await clienteHttp.post(rutas.recuperacionContrasena, datos, { publica: true, signal });
  },
};
