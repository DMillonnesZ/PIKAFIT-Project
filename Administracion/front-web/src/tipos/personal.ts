/** Contrato de la API del personal (back: personal/api/serializers.py). */
import type { Rol, SedeDeCuenta } from "./autenticacion";

/** activo · inactivo (no puede entrar) · pendiente (aún no usa su código de activación) */
export type EstadoPersonal = "activo" | "inactivo" | "pendiente";

export interface MiembroPersonal {
  identificador: string;
  nombres: string;
  apellidos: string;
  correo: string;
  /** Vacío en las cuentas creadas antes por comando. */
  dni: string;
  rol: Rol;
  /** Solo personal de clínica: su clínica afiliada. */
  clinica: { identificador: string; nombre: string } | null;
  /** Solo administradores del gimnasio; null = sin sede (acceso total, cuentas anteriores a las sedes). */
  sede: SedeDeCuenta | null;
  estado: EstadoPersonal;
  ultimo_acceso: string | null;
  fecha_creacion: string;
}

export interface PeticionCrearPersonal {
  nombres: string;
  apellidos: string;
  dni: string;
  correo: string;
  rol: Rol;
  /** Identificador de la clínica (personal de clínica). Obligatoria para esos roles. */
  clinica?: string | null;
  /** Identificador de la sede (administradores del gimnasio). Obligatoria cuando ya hay sedes activas. */
  sede?: string | null;
}

/** Solo los datos que cambian; el correo no se edita. */
export type PeticionEditarPersonal = Partial<Omit<PeticionCrearPersonal, "correo">>;

export interface RespuestaReenvioActivacion {
  mensaje: string;
  vigencia_segundos: number;
  reenvio_segundos: number;
}
