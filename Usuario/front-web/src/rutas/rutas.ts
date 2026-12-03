/**
 * URLs del front de socios. Ningún componente escribe una ruta a mano: usa RUTAS.
 */
export const RUTAS = {
  raiz: "/",
  acceso: "/acceso",
  recuperar: "/acceso/recuperar",
  verificarCodigo: "/acceso/recuperar/codigo",
  nuevaContrasena: "/acceso/recuperar/nueva-contrasena",
  autorizacionVencida: "/acceso/recuperar/autorizacion-vencida",
  contrasenaActualizada: "/acceso/contrasena-actualizada",
  activar: "/acceso/activar",
  activarContrasena: "/acceso/activar/contrasena",
  activacionVencida: "/acceso/activar/autorizacion-vencida",
  // Espacio del socio (con sesión)
  inicio: "/inicio",
  clinica: "/clinicas/:identificador",
  // Espacio del socio tras el chequeo: las secciones de la barra de abajo
  resultados: "/resultados",
  rutina: "/rutina",
  coach: "/coach",
  qr: "/qr",
  comunicados: "/comunicados",
  perfil: "/perfil",
} as const;

/** Pantallas del espacio del socio tras el chequeo: llevan la barra de secciones abajo. */
export const RUTAS_ESPACIO: readonly string[] = [
  RUTAS.coach,
  RUTAS.rutina,
  RUTAS.resultados,
  RUTAS.qr,
  RUTAS.comunicados,
  RUTAS.perfil,
];

/** URL del detalle de una clínica ("Cómo llegar"). */
export function rutaClinica(identificador: string): string {
  return RUTAS.clinica.replace(":identificador", encodeURIComponent(identificador));
}
