/** URLs del front. Ningún componente escribe una ruta a mano: usa RUTAS. */
export const RUTAS = {
  inicio: "/",
  acceso: "/acceso",
  recuperar: "/acceso/recuperar",
  verificarCodigo: "/acceso/recuperar/codigo",
  nuevaContrasena: "/acceso/recuperar/nueva-contrasena",
  autorizacionVencida: "/acceso/recuperar/autorizacion-vencida",
  contrasenaActualizada: "/acceso/contrasena-actualizada",
  panel: "/panel",
  configuracion: "/panel/configuracion",
} as const;