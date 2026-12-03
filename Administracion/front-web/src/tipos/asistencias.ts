/** Contrato de la API de asistencias (back: asistencias/api/serializers.py). */
import type { ClaveRango, FiltroRango, Opcion } from "./reportes";

export interface SocioDeAsistencia {
  identificador: string;
  nombre_completo: string;
  dni: string;
}

export interface SedeDeAsistencia {
  identificador: string;
  nombre: string;
}

export type TipoMovimiento = "ingreso" | "salida";
/** qr: el escáner leyó el pase · manual: se ingresó el DNI. */
export type MetodoAsistencia = "qr" | "manual";

/** Lo que responde el escáner al leer un pase o un DNI. */
export interface RegistroAsistencia {
  /** registrada: ingreso · salida_registrada: salida · ya_registrada: no cambió nada (solo avisa). */
  estado: "registrada" | "salida_registrada" | "ya_registrada";
  /** Lo último que quedó registrado hoy. */
  tipo: TipoMovimiento;
  mensaje: string;
  /** Momento de lo último registrado (ingreso o salida). */
  fecha: string;
  ingreso: string;
  salida: string | null;
  socio: SocioDeAsistencia & {
    plan: string;
    /** "Vence en 12 días", "Vence hoy"… */
    estado_detalle: string;
    sede: SedeDeAsistencia | null;
  };
  /** El socio es de otra sede (igual puede entrar). */
  otra_sede: boolean;
}

/** Una asistencia (ingreso y, si salió, su salida): historial del socio. */
export interface Asistencia {
  fecha: string;
  salida: string | null;
  socio: SocioDeAsistencia | null;
  sede: SedeDeAsistencia | null;
  registrada_por: string;
  metodo: MetodoAsistencia;
}

export interface PaginaAsistencias {
  resultados: Asistencia[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

/** Un ingreso o una salida del historial. */
export interface Movimiento {
  tipo: TipoMovimiento;
  fecha: string;
  socio: SocioDeAsistencia | null;
  sede: SedeDeAsistencia | null;
  plan: string;
  registrada_por: string;
  metodo: MetodoAsistencia;
}

export interface PaginaMovimientos {
  resultados: Movimiento[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
  ingresos: number;
  salidas: number;
  rango: { desde: string; hasta: string; texto: string };
}

/** Filtros del historial; vacío = sin filtrar. */
export interface FiltrosMovimientos {
  rango: FiltroRango;
  /** Varias separadas por comas. */
  sede: string;
  tipo: TipoMovimiento | "";
  busqueda: string;
}

export type OpcionRango = Opcion<ClaveRango>;

/** Última lectura del escáner (o del DNI) que muestra la tarjeta de resultado. */
export type Lectura =
  | { tipo: "exito"; registro: RegistroAsistencia }
  | { tipo: "error"; titulo: string; mensaje: string };
