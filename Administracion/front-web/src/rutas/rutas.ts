/**
 * URLs del front. Ningún componente escribe una ruta a mano: usa RUTAS.
 * Dos zonas: /panel para el personal del gimnasio y /clinica para el de las clínicas afiliadas.
 */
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
  // Zona del gimnasio (administración general y de sede)
  panel: "/panel",
  configuracion: "/panel/configuracion",
  personal: "/panel/personal",
  sedes: "/panel/sedes",
  clinicas: "/panel/clinicas",
  socios: "/panel/socios",
  asistencias: "/panel/asistencias",
  planes: "/panel/planes",
  maquinas: "/panel/maquinas",
  catalogo: "/panel/catalogo",
  comunicados: "/panel/comunicados",
  reportes: "/panel/reportes",
  // Zona de la clínica (su jefe y su recepción)
  clinica: "/clinica",
  recepcion: "/clinica/recepcionista",
  // Solo el jefe de la clínica
  sociosAtendidos: "/clinica/historial",
  recepcionistas: "/clinica/personal",
  miClinica: "/clinica/configuracion",
  // Dirección anterior de la recepción: redirige a la nueva por si alguien la tiene guardada
  recepcionAnterior: "/panel/recepcion",
} as const;