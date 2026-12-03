/** Contrato de la recepción de la clínica (back: clinicas/aplicacion/atenciones.py). */
import type { PersonasTarjeta } from "./personas";

export type EstadoAtencion = "pendiente" | "atendida";

/** Lo único que la clínica ve del socio: nunca su plan ni su membresía (eso es del gimnasio). */
export interface SocioDeAtencion {
  identificador: string;
  nombre_completo: string;
  dni: string;
}

/** Solicitud de atención que el socio pidió en la app para esta clínica. */
export interface Atencion {
  codigo: string;
  estado: EstadoAtencion;
  /** null si el socio se eliminó. */
  socio: SocioDeAtencion | null;
  creada_en: string;
  /** La solicitud vale hasta el final del día. */
  vence_en: string;
  atendida_en: string | null;
  /** Hasta cuándo sirve el último QR generado (null: no hay uno vigente). */
  qr_vigente_hasta: string | null;
  /** Ya se le generó un QR (si qr_vigente_hasta es null, ese QR venció). */
  qr_generado: boolean;
  /** Quién generó el QR que el socio escaneó. */
  atendida_por: string | null;
}

/** QR que genera la recepción y escanea el socio con la app. */
export interface QrAtencion {
  codigo: string;
  /** SVG listo para mostrar (lo arma el back). */
  svg: string;
  expira_en: string;
  segundos: number;
}

/** Página de resultados del back (historial, socios atendidos, visitas). */
export interface Pagina<T> {
  resultados: T[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

export type PaginaAtenciones = Pagina<Atencion>;

export interface ResumenRecepcion {
  pendientes: number;
  atendidas_hoy: number;
  atendidas_semana: number;
  /** Los socios de cada tarjeta (nombre y DNI). */
  personas: { pendientes: PersonasTarjeta; atendidas_hoy: PersonasTarjeta; atendidas_semana: PersonasTarjeta };
}

/** Historial: el recepcionista ve hoy; el administrador de la clínica elige desde y hasta ("AAAA-MM-DD"). */
export interface FiltrosAtenciones {
  dni: string;
  desde: string;
  hasta: string;
}
