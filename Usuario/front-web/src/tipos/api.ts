/** Contrato del cuerpo de error que devuelve el back de Usuario (shared/exception/ErrorResponse). */

export type CodigoErrorApi =
  | "DATOS_INVALIDOS"
  | "PETICION_INVALIDA"
  | "CREDENCIALES_INVALIDAS"
  | "CUENTA_NO_ACTIVADA"
  | "NO_REGISTRADO"
  | "GOOGLE_INVALIDO"
  | "NO_AUTENTICADO"
  | "SESION_INVALIDA"
  | "CUENTA_INACTIVA"
  | "CHEQUEO_PENDIENTE"
  | "SIN_PERMISO"
  | "NO_ENCONTRADO"
  | "METODO_NO_PERMITIDO"
  | "DATO_DUPLICADO"
  | "OPERACION_NO_PERMITIDA"
  | "ARCHIVO_MUY_GRANDE"
  | "CODIGO_INVALIDO_O_VENCIDO"
  | "CODIGO_VENCIDO"
  | "DEMASIADAS_SOLICITUDES"
  | "INTENTOS_AGOTADOS"
  | "ERROR_INTERNO"
  | "SERVICIO_NO_DISPONIBLE";

/** Códigos que solo genera el front, cuando el back no llegó a responder. */
type CodigoErrorCliente = "SIN_CONEXION" | "TIEMPO_AGOTADO" | "ERROR_DESCONOCIDO";

export type CodigoError = CodigoErrorApi | CodigoErrorCliente;

/** Errores por campo: { correo: ["Ingresa un correo electrónico válido."] } */
export type ErroresPorCampo = Record<string, string[]>;

export interface CuerpoError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  codigo: CodigoErrorApi;
  errors: ErroresPorCampo;
}
