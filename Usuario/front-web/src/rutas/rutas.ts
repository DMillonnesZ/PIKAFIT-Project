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
  resultados: "/resultados",
} as const;

/** URL del detalle de una clínica ("Cómo llegar"). */
export function rutaClinica(identificador: string): string {
  return RUTAS.clinica.replace(":identificador", encodeURIComponent(identificador));
}
