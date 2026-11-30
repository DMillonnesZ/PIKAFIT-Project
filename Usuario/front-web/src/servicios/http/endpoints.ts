/**
 * Rutas de la API de Usuario (socios), relativas a la baseURL del clienteHttp (…/api/v1).
 * Si el back cambia una ruta, solo se toca este archivo.
 */
export const ENDPOINTS = {
  autenticacion: {
    sesion: "/auth/sesion",
    google: "/auth/sesion/google",
    renovacion: "/auth/sesion/renovacion",
    cierre: "/auth/sesion/cierre",
    activacionVerificacion: "/auth/activacion/verificacion",
    activacion: "/auth/activacion",
    recuperacion: "/auth/recuperacion",
    recuperacionVerificacion: "/auth/recuperacion/verificacion",
    recuperacionContrasena: "/auth/recuperacion/contrasena",
  },
  sesion: {
    estado: "/sesion",
  },
} as const;
