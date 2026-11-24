/** Contrato del cuerpo de error que devuelve el back (core/excepciones.py). */

export type CodigoErrorApi =
  | "DATOS_INVALIDOS"
  | "PETICION_INVALIDA"
  | "REGLA_DE_NEGOCIO"
  | "CREDENCIALES_INVALIDAS"
  | "NO_AUTENTICADO"
  | "SESION_INVALIDA"
  | "CUENTA_INACTIVA"
  | "CLINICA_INACTIVA"
  | "SIN_PERMISO"
  | "NO_ENCONTRADO"
  | "METODO_NO_PERMITIDO"
  | "CONFLICTO"
  | "DATO_DUPLICADO"
  | "SOCIO_RENOVABLE"
  | "OPERACION_NO_PERMITIDA"
  | "ARCHIVO_MUY_GRANDE"
  | "PASE_INVALIDO"
  | "PASE_VENCIDO"
  | "ACCESO_NO_PERMITIDO"
  | "CODIGO_INVALIDO_O_VENCIDO"
  | "RESTABLECIMIENTO_INVALIDO_O_VENCIDO"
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
