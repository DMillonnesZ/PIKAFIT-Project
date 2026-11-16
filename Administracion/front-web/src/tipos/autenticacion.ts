/**
 * Contratos de la API de autenticación (cuenta/api/serializers.py y cuenta/api/views.py).
 * Los nombres van en snake_case, igual que el JSON del back.
 */

export type Rol = "administrador_gimnasio" | "administrador_clinica" | "recepcionista_clinica";

/** Sede asignada a un administrador del gimnasio. */
export interface SedeDeCuenta {
  identificador: string;
  nombre: string;
  principal: boolean;
}

/**
 * Alcance del administrador del gimnasio (HU-006): "general" (sede principal o sin sede) ve todo el panel;
 * "sede" solo ve lo de su sede y no entra a Personal, Clínicas ni Configuración.
 */
export type Alcance = "general" | "sede";

type Organizacion =
  | { tipo: "gimnasio"; clinica_id: null; alcance: Alcance; sede: SedeDeCuenta | null }
  | { tipo: "clinica"; clinica_id: string; clinica: { identificador: string; nombre: string } | null };

export interface Administrador {
  identificador: string;
  correo: string;
  nombres: string;
  apellidos: string;
  rol: Rol;
  organizacion: Organizacion;
  ultimo_acceso: string | null;
}

// Peticiones
export interface PeticionInicioSesion {
  correo: string;
  contrasena: string;
}

export interface PeticionRenovacion {
  token_renovacion: string;
}

export interface PeticionRecuperacion {
  correo: string;
}

export interface PeticionVerificacion {
  correo: string;
  codigo: string;
}

export interface PeticionRestablecimiento {
  token_restablecimiento: string;
  nueva_contrasena: string;
}

// Respuestas (GET sesion devuelve un Administrador; DELETE sesion y restablecimiento, 204 sin cuerpo)
export interface RespuestaInicioSesion {
  token_acceso: string;
  token_renovacion: string;
  tipo_token: "Bearer";
  expira_en_segundos: number;
  usuario: Administrador;
}

export interface RespuestaRenovacion {
  token_acceso: string;
  tipo_token: "Bearer";
  expira_en_segundos: number;
}

export interface RespuestaRecuperacion {
  mensaje: string;
  vigencia_segundos: number;
  reenvio_segundos: number;
}

export interface RespuestaVerificacion {
  token_restablecimiento: string;
  expira_en_segundos: number;
}