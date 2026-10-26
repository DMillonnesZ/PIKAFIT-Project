import type {
  Administrador,
  PeticionInicioSesion,
  PeticionRecuperacion,
  PeticionRestablecimiento,
  PeticionVerificacion,
  RespuestaInicioSesion,
  RespuestaRecuperacion,
  RespuestaVerificacion,
} from "@/tipos/autenticacion";
import { almacenTokens } from "./http/almacenTokens";
import { clienteHttp, renovarTokenAcceso } from "./http/clienteHttp";
import { ENDPOINTS } from "./http/endpoints";

/** Permite cancelar la petición (AbortController) si el componente se desmonta. */
interface Opciones {
  signal?: AbortSignal;
}

const rutas = ENDPOINTS.autenticacion;

/**
 * Llamadas a la API de autenticación. Cada función devuelve los datos ya listos
 * o lanza un ErrorApi; las páginas nunca tocan axios ni las URL.
 */
export const autenticacionServicio = {
  /** ¿Hay una sesión que se pueda recuperar al recargar la página? */
  haySesionGuardada(): boolean {
    return almacenTokens.obtenerRenovacion() !== null;
  },

  /** Borra los tokens locales sin llamar al back (cuenta desactivada o sesión que no se pudo recuperar). */
  olvidarSesion(): void {
    almacenTokens.limpiar();
  },

  /** POST sesion: valida las credenciales, guarda los tokens y devuelve la cuenta. */
  async iniciarSesion(datos: PeticionInicioSesion, { signal }: Opciones = {}): Promise<Administrador> {
    const { data } = await clienteHttp.post<RespuestaInicioSesion>(rutas.sesion, datos, {
      publica: true,
      signal,
    });
    almacenTokens.guardarSesion(data.token_acceso, data.token_renovacion);
    return data.usuario;
  },

  /**
   * GET sesion: datos de la cuenta conectada.
   * Al recargar la página el token de acceso (en memoria) ya no existe: se renueva PRIMERO con el
   * de renovación, en vez de enviar una consulta que de antemano se sabe que dará 401.
   */
  async obtenerSesion({ signal }: Opciones = {}): Promise<Administrador> {
    if (!almacenTokens.obtenerAcceso() && almacenTokens.obtenerRenovacion()) {
      await renovarTokenAcceso();
    }
    const { data } = await clienteHttp.get<Administrador>(rutas.sesion, { signal });
    return data;
  },

  /** DELETE sesion: cierra la sesión en el back y, pase lo que pase, borra los tokens locales. */
  async cerrarSesion(): Promise<void> {
    try {
      await clienteHttp.delete(rutas.sesion);
    } finally {
      almacenTokens.limpiar();
    }
  },

  /** Paso 1 de la recuperación: envía el código de 6 dígitos al correo. */
  async solicitarCodigo(
    datos: PeticionRecuperacion,
    { signal }: Opciones = {},
  ): Promise<RespuestaRecuperacion> {
    const { data } = await clienteHttp.post<RespuestaRecuperacion>(rutas.recuperacion, datos, {
      publica: true,
      signal,
    });
    return data;
  },

  /** Paso 2: valida el código y devuelve la autorización para cambiar la contraseña. */
  async verificarCodigo(
    datos: PeticionVerificacion,
    { signal }: Opciones = {},
  ): Promise<RespuestaVerificacion> {
    const { data } = await clienteHttp.post<RespuestaVerificacion>(rutas.verificacion, datos, {
      publica: true,
      signal,
    });
    return data;
  },

  /** Paso 3: guarda la nueva contraseña (204, sin cuerpo). */
  async restablecerContrasena(
    datos: PeticionRestablecimiento,
    { signal }: Opciones = {},
  ): Promise<void> {
    await clienteHttp.post(rutas.restablecimiento, datos, { publica: true, signal });
  },
};