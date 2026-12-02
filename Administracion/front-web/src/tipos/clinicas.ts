/** Contrato de la API de clínicas afiliadas (back: clinicas/api/serializers.py). */
import type { EstadoPersonal } from "./personal";

export type DiaSemana = "lunes" | "martes" | "miercoles" | "jueves" | "viernes" | "sabado" | "domingo";

/** Horario de un día. Cerrado: apertura y cierre vacíos. Horas "HH:MM" en 24 horas. */
export interface HorarioDia {
  dia: DiaSemana;
  abierto: boolean;
  apertura: string;
  cierre: string;
}

export interface JefeDeClinica {
  identificador: string;
  nombre: string;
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
  /** Requisitos que registra la gerencia al afiliarla y luego mantiene la propia clínica. */
  requisitos: string[];
  /** Lo que ve el socio: el paso del QR primero y luego los requisitos. */
  guia: string[];
  activa: boolean;
  /** Si atiende en este momento según su horario (hora de Lima). */
  abierta_ahora: boolean;
  /** Si está cerrada: "Abre hoy a las 08:00" (vacío si atiende ahora o no tiene horario). */
  proxima_apertura: string;
  foto_url: string | null;
  /** Sus jefes de clínica (solo para el personal del gimnasio; null para la clínica). */
  jefes: JefeDeClinica[] | null;
  /** Cuántos recepcionistas registró la clínica (los gestiona ella; null para la clínica). */
  recepcionistas: number | null;
  fecha_creacion: string;
}

/** Lo que mantiene la gerencia general: quién es la clínica y dónde está. */
export type AfiliacionClinica = Pick<
  Clinica,
  "nombre" | "ruc" | "descripcion" | "direccion" | "departamento" | "provincia" | "distrito" | "latitud" | "longitud"
>;

/** Al afiliarla también van su contacto, horario y guía; después los mantiene la propia clínica. */
export type DatosClinica = AfiliacionClinica & Pick<Clinica, "telefono" | "correo" | "horario" | "requisitos">;

/** La gerencia solo edita la afiliación. */
export type PeticionEditarClinica = Partial<AfiliacionClinica>;
