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
    contrasena: "/sesion/contrasena",
  },
  perfil: {
    yo: "/socios/yo",
    foto: "/socios/yo/foto",
  },
  clinicas: {
    cercanas: "/clinicas/cercanas",
    detalle: (identificador: string) => `/clinicas/${encodeURIComponent(identificador)}`,
    ruta: (identificador: string) => `/clinicas/${encodeURIComponent(identificador)}/ruta`,
    pedirAtencion: (identificador: string) => `/clinicas/${encodeURIComponent(identificador)}/atencion`,
  },
  pase: "/pase",
  atencion: {
    actual: "/atencion",
    escaneo: "/atencion/escaneo",
  },
  resultados: {
    lista: "/resultados",
    archivo: (codigo: string) => `/resultados/${encodeURIComponent(codigo)}/archivo`,
    eliminar: (codigo: string) => `/resultados/${encodeURIComponent(codigo)}`,
  },
  comunicados: {
    lista: "/comunicados",
    detalle: (identificador: string) => `/comunicados/${encodeURIComponent(identificador)}`,
    avisos: "/comunicados/avisos",
    noLeidos: "/comunicados/no-leidos",
    vistos: "/comunicados/vistos",
  },
  ia: {
    rutinas: "/rutinas",
    rutina: (codigo: string) => `/rutinas/${encodeURIComponent(codigo)}`,
    recomendacion: "/rutinas/recomendacion",
    coach: "/coach/mensajes",
    transcripcion: "/coach/transcripcion",
  },
} as const;
