/**
 * Rutas de la API de Administración, relativas a la baseURL del clienteHttp (…/api/v1).
 * Si el back cambia una ruta, solo se toca este archivo.
 */
export const ENDPOINTS = {
  autenticacion: {
    sesion: "/auth/sesion",
    renovacion: "/auth/sesion/renovacion",
    recuperacion: "/auth/contrasena/recuperacion",
    verificacion: "/auth/contrasena/verificacion",
    restablecimiento: "/auth/contrasena/restablecimiento",
  },
  parametros: {
    lista: "/parametros",
  },
  panel: {
    resumen: "/panel/resumen",
  },
  personal: {
    lista: "/personal",
    miembro: (identificador: string) => `/personal/${encodeURIComponent(identificador)}`,
    estado: (identificador: string) => `/personal/${encodeURIComponent(identificador)}/estado`,
    codigoActivacion: (identificador: string) =>
      `/personal/${encodeURIComponent(identificador)}/codigo-activacion`,
  },
  recepcion: {
    miClinica: "/clinica",
    resumen: "/clinica/resumen",
    atenciones: "/clinica/atenciones",
    pendientes: "/clinica/atenciones/pendientes",
    atencion: (codigo: string) => `/clinica/atenciones/${encodeURIComponent(codigo)}`,
    qr: (codigo: string) => `/clinica/atenciones/${encodeURIComponent(codigo)}/qr`,
    panel: "/clinica/panel",
    socios: "/clinica/socios",
    socio: (identificador: string) => `/clinica/socios/${encodeURIComponent(identificador)}`,
    recepcionistas: "/clinica/recepcionistas",
    recepcionista: (identificador: string) => `/clinica/recepcionistas/${encodeURIComponent(identificador)}`,
    estadoRecepcionista: (identificador: string) =>
      `/clinica/recepcionistas/${encodeURIComponent(identificador)}/estado`,
    codigoRecepcionista: (identificador: string) =>
      `/clinica/recepcionistas/${encodeURIComponent(identificador)}/codigo-activacion`,
  },
  clinicas: {
    lista: "/clinicas",
    clinica: (identificador: string) => `/clinicas/${encodeURIComponent(identificador)}`,
    estado: (identificador: string) => `/clinicas/${encodeURIComponent(identificador)}/estado`,
    foto: (identificador: string) => `/clinicas/${encodeURIComponent(identificador)}/foto`,
  },
  sedes: {
    lista: "/sedes",
    sede: (identificador: string) => `/sedes/${encodeURIComponent(identificador)}`,
    estado: (identificador: string) => `/sedes/${encodeURIComponent(identificador)}/estado`,
    principal: (identificador: string) => `/sedes/${encodeURIComponent(identificador)}/principal`,
    foto: (identificador: string) => `/sedes/${encodeURIComponent(identificador)}/foto`,
    ubigeo: "/ubigeo",
  },
  planes: {
    lista: "/planes",
    resumen: "/planes/resumen",
    plan: (identificador: string) => `/planes/${encodeURIComponent(identificador)}`,
    estado: (identificador: string) => `/planes/${encodeURIComponent(identificador)}/estado`,
    foto: (identificador: string) => `/planes/${encodeURIComponent(identificador)}/foto`,
    icono: (identificador: string) => `/planes/${encodeURIComponent(identificador)}/icono`,
    suscripciones: (identificador: string) => `/planes/${encodeURIComponent(identificador)}/suscripciones`,
  },
  asistencias: {
    lista: "/asistencias",
    movimientos: "/asistencias/movimientos",
    deSocio: (identificador: string) => `/socios/${encodeURIComponent(identificador)}/asistencias`,
  },
  socios: {
    lista: "/socios",
    resumen: "/socios/resumen",
    socio: (identificador: string) => `/socios/${encodeURIComponent(identificador)}`,
    estado: (identificador: string) => `/socios/${encodeURIComponent(identificador)}/estado`,
    membresias: (identificador: string) => `/socios/${encodeURIComponent(identificador)}/membresias`,
    codigoActivacion: (identificador: string) => `/socios/${encodeURIComponent(identificador)}/codigo-activacion`,
  },
  comunicados: {
    lista: "/comunicados",
    resumen: "/comunicados/resumen",
    comunicado: (identificador: string) => `/comunicados/${encodeURIComponent(identificador)}`,
    accion: (identificador: string, accion: "publicar" | "archivar" | "duplicar" | "foto") =>
      `/comunicados/${encodeURIComponent(identificador)}/${accion}`,
  },
  reportes: {
    opciones: "/reportes/opciones",
    datos: (tipo: string) => `/reportes/${encodeURIComponent(tipo)}`,
    descargas: "/reportes/descargas",
    archivo: (identificador: string) => `/reportes/descargas/${encodeURIComponent(identificador)}/archivo`,
  },
  maquinas: {
    lista: "/maquinas",
    resumen: "/maquinas/resumen",
    catalogo: "/maquinas/catalogo",
    opcion: (identificador: string) => `/maquinas/catalogo/${encodeURIComponent(identificador)}`,
    maquina: (identificador: string) => `/maquinas/${encodeURIComponent(identificador)}`,
    estado: (identificador: string) => `/maquinas/${encodeURIComponent(identificador)}/estado`,
    foto: (identificador: string) => `/maquinas/${encodeURIComponent(identificador)}/foto`,
    qr: (identificador: string) => `/maquinas/${encodeURIComponent(identificador)}/qr`,
  },
  rutinas: {
    lista: "/rutinas",
    resumen: "/rutinas/resumen",
    maquinas: "/rutinas/maquinas",
    clasificacion: "/rutinas/clasificacion",
    rutina: (identificador: string) => `/rutinas/${encodeURIComponent(identificador)}`,
    destacada: (identificador: string) => `/rutinas/${encodeURIComponent(identificador)}/destacada`,
    portada: (identificador: string) => `/rutinas/${encodeURIComponent(identificador)}/portada`,
    portadaIa: (identificador: string) => `/rutinas/${encodeURIComponent(identificador)}/portada/ia`,
    medio: (identificador: string, clave: string) =>
      `/rutinas/${encodeURIComponent(identificador)}/ejercicios/${encodeURIComponent(clave)}/medio`,
    medioIa: (identificador: string, clave: string) =>
      `/rutinas/${encodeURIComponent(identificador)}/ejercicios/${encodeURIComponent(clave)}/medio/ia`,
  },
} as const;