/**
 * Contratos de la API de cuenta del socio (back de Usuario: AuthRequests y AuthResponses).
 * Los nombres van en snake_case, igual que el JSON del back.
 */

/** Lo que falta hacer antes del inicio, en orden: aceptar términos nuevos, completar el análisis… */
export type Pendiente = "terminos" | "analisis" | "atencion" | "resultados" | (string & {});

export interface Socio {
  identificador: string;
  nombres: string;
  apellidos: string;
  correo: string;
  pendientes: Pendiente[];
}

// Peticiones
export interface PeticionInicioSesion {
  correo: string;
  contrasena: string;
}

export interface PeticionGoogle {
  id_token: string;
}

export interface PeticionRenovacion {
  token_renovacion: string;
}

export interface PeticionCorreo {
  correo: string;
}

export interface PeticionCodigo {
  correo: string;
  codigo: string;
}

export interface PeticionActivacion {
  autorizacion: string;
  contrasena: string;
  acepta_terminos: boolean;
}

export interface PeticionNuevaContrasena {
  autorizacion: string;
  contrasena: string;
}

// Respuestas
/** Inicio de sesión, activación y renovación: el token de renovación cambia en cada uso. */
export interface RespuestaSesion {
  token_acceso: string;
  acceso_expira_en: string;
  token_renovacion: string;
  renovacion_expira_en: string;
  socio: Socio;
}

/** Permiso de un solo paso (crear o cambiar la contraseña) después de verificar el código. */
export interface RespuestaAutorizacion {
  autorizacion: string;
}

export interface RespuestaMensaje {
  mensaje: string;
}
