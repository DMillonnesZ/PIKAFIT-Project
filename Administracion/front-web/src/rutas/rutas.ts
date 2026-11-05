/** URLs del front. Ningún componente escribe una ruta a mano: usa RUTAS. */
export const RUTAS = {
  inicio: "/",
  acceso: "/acceso",
  recuperar: "/acceso/recuperar",
  verificarCodigo: "/acceso/recuperar/codigo",
  nuevaContrasena: "/acceso/recuperar/nueva-contrasena",
  autorizacionVencida: "/acceso/recuperar/autorizacion-vencida",
  contrasenaActualizada: "/acceso/contrasena-actualizada",
  activar: "/acceso/activar",
  activarContrasena: "/acceso/activar/contrasena",
  cuentaActivada: "/acceso/cuenta-activada",
  panel: "/panel",
  configuracion: "/panel/configuracion",
  personal: "/panel/personal",
  sedes: "/panel/sedes",
  clinicas: "/panel/clinicas",
} as const;