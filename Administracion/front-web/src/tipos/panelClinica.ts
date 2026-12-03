/** Contrato del Inicio del administrador de la clínica y de sus socios atendidos (back: clinicas/aplicacion/atenciones.py). */
import type { PersonasTarjeta } from "./personas";
import type { Atencion, Pagina, SocioDeAtencion } from "./recepcion";

/** Periodo de las estadísticas en días (hoy incluido). */
export type DiasPanel = 7 | 30 | 90;

export interface IndicadorClinica {
  total: number;
  /** Total del periodo anterior de la misma duración. */
  anterior: number;
  /** % frente al periodo anterior (null: antes no hubo atenciones). */
  variacion: number | null;
}

export interface PuntoSerie {
  /** "20 nov", "09:00" (lo arma el back). */
  etiqueta: string;
  total: number;
}

export interface PanelClinica {
  dias: DiasPanel;
  /** El periodo más corto que llega a la última atención (null: ninguna en 90 días). */
  periodo_con_atenciones: DiasPanel | null;
  pendientes: number;
  atendidas_hoy: number;
  atenciones: IndicadorClinica;
  /** Socios distintos atendidos. */
  socios: IndicadorClinica;
  por_dia: PuntoSerie[];
  /** De la primera a la última hora con atenciones (vacío si no hubo). */
  por_hora: PuntoSerie[];
  /** Quién generó el QR de cada atención, de más a menos. */
  por_recepcionista: { nombre: string; total: number }[];
  /** Las últimas atendidas (cualquier fecha). */
  ultimas: Atencion[];
  /** Socios de cada tarjeta: los que esperan su QR, los atendidos hoy y los atendidos en el periodo. */
  personas: { pendientes: PersonasTarjeta; atendidas_hoy: PersonasTarjeta; periodo: PersonasTarjeta };
}

export interface SocioAtendido {
  /** null si el socio se eliminó. */
  socio: SocioDeAtencion | null;
  visitas: number;
  ultima_visita: string;
}

export type PaginaSociosAtendidos = Pagina<SocioAtendido>;

export interface VisitasSocio extends Pagina<Atencion> {
  socio: SocioDeAtencion;
}
