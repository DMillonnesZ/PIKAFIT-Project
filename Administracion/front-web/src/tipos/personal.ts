/** Contrato de la API del personal (back: personal/api/serializers.py). */
import type { Rol, SedeDeCuenta } from "./autenticacion";

/** activo · inactivo (no puede entrar) · pendiente (aún no usa su código de activación) */
export type EstadoPersonal = "activo" | "inactivo" | "pendiente";

/**
 * Nombre visible de la cuenta (lo calcula el back). En el gimnasio depende de la sede: en la principal es la gerencia
 * general; en otra, el jefe de esa sede.
 */
export type Cargo = "gerente_general" | "jefe_sede" | "jefe_clinica" | "recepcionista";

export interface MiembroPersonal {
  identificador: string;
  nombres: string;
  apellidos: string;
  correo: string;
  /** Vacío en las cuentas creadas antes por comando. No llega cuando un jefe de sede solo consulta. */
  dni?: string;
  rol: Rol;
  cargo: Cargo;
  /** Solo personal de clínica: su clínica afiliada. */
  clinica: { identificador: string; nombre: string } | null;
  /** Solo personal del gimnasio; null = sin sede (acceso total, cuentas anteriores a las sedes). */
  sede: SedeDeCuenta | null;
  estado: EstadoPersonal;
  /** No llega cuando un jefe de sede solo consulta. */
  ultimo_acceso?: string | null;
  fecha_creacion: string;
}

export interface PeticionCrearPersonal {
  nombres: string;
  apellidos: string;
  dni: string;
  correo: string;
  /** Lo usa el personal del gimnasio; el de los recepcionistas lo pone el back. */
  cargo: Cargo;
  /** Identificador de la clínica: obligatoria para el jefe de clínica. */
  clinica?: string | null;
  /** Identificador de la sede: obligatoria para el jefe de sede (no puede ser la principal). */
  sede?: string | null;
}

/** Solo los datos que cambian; el correo no se edita. */
export type PeticionEditarPersonal = Partial<Omit<PeticionCrearPersonal, "correo">>;

export interface RespuestaReenvioActivacion {
  mensaje: string;
  vigencia_segundos: number;
  reenvio_segundos: number;
}
