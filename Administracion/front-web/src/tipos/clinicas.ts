/** Contrato de la API de clínicas afiliadas (back: clinicas/api/serializers.py). */
import type { EstadoPersonal } from "./personal";
import type { Rol } from "./autenticacion";

export type DiaSemana = "lunes" | "martes" | "miercoles" | "jueves" | "viernes" | "sabado" | "domingo";

/** Horario de un día. Cerrado: apertura y cierre vacíos. Horas "HH:MM" en 24 horas. */
export interface HorarioDia {
  dia: DiaSemana;
  abierto: boolean;
  apertura: string;
  cierre: string;
}

export interface PersonalDeClinica {
  identificador: string;
  nombre: string;
  rol: Rol;
  estado: EstadoPersonal;
}

export interface Clinica {
  identificador: string;
  nombre: string;
  ruc: string;
  descripcion: string;
  direccion: string;
  departamento: string;
  provincia: string;
  distrito: string;
  latitud: number | null;
  longitud: number | null;
  telefono: string;
  correo: string;
  /** Siempre los 7 días, de lunes a domingo. */
  horario: HorarioDia[];
  /** "Lun – Vie 08:00–18:00 · Sáb 08:00–13:00" (lo arma el back). */
  horario_resumen: string;
  /** Requisitos que escribe el gimnasio. */
  requisitos: string[];
  /** Lo que ve el socio: el paso del QR primero y luego los requisitos. */
  guia: string[];
  activa: boolean;
  foto_url: string | null;
  /** Personal asignado; null para un administrador de sede (no lo ve). */
  personal: PersonalDeClinica[] | null;
  fecha_creacion: string;
}

export type DatosClinica = Pick<
  Clinica,
  | "nombre"
  | "ruc"
  | "descripcion"
  | "direccion"
  | "departamento"
  | "provincia"
  | "distrito"
  | "latitud"
  | "longitud"
  | "telefono"
  | "correo"
  | "horario"
  | "requisitos"
>;

export type PeticionEditarClinica = Partial<DatosClinica>;

export interface EventoHistorial {
  fecha: string;
  responsable: string;
  accion: string;
}
