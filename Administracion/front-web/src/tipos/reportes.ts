/** Contrato de la API de reportes (back: reportes/aplicacion/services.py y datos.py, y reportes/api/serializers.py). */

export type TipoReporte =
  | "resumen"
  | "socios"
  | "ventas"
  | "asistencias"
  | "actividad"
  | "personal"
  | "instalaciones";
export type FormatoReporte = "xlsx" | "pdf";
/** "hoy" y "ayer" solo los usa el historial de asistencias; los reportes usan los demás. */
export type ClaveRango =
  | "hoy"
  | "ayer"
  | "7_dias"
  | "30_dias"
  | "90_dias"
  | "mes"
  | "mes_anterior"
  | "anio"
  | "personalizado";

export interface Opcion<T extends string = string> {
  valor: T;
  texto: string;
}

export interface OpcionesReportes {
  /** Las pestañas que puede ver (Actividad y Personal: solo la administración general). */
  tipos: Opcion<TipoReporte>[];
  rangos: Opcion<ClaveRango>[];
  formatos: Opcion<FormatoReporte>[];
  tamanos_pagina: number[];
  /** Filtros de la bitácora (pestaña Actividad): cada módulo con sus acciones. Vacío si no ve Actividad. */
  modulos: ModuloBitacora[];
}

export interface ModuloBitacora extends Opcion {
  acciones: Opcion[];
}

/** Filtros de la pestaña Actividad (la bitácora); vacíos = sin filtrar. registro: el historial de un registro. */
export interface FiltrosActividad {
  modulo: string;
  accion: string;
  /** Código de la cuenta que hizo la acción. */
  responsable: string;
  /** Identificador del plan, clínica, comunicado… cuyo historial completo se ve. */
  registro: string;
}

/** Rango elegido; desde y hasta ("2026-11-01") solo con "personalizado". */
export interface FiltroRango {
  rango: ClaveRango;
  desde: string;
  hasta: string;
}

/** Filtros propios de la pestaña Asistencias: plan (identificador) y estado de la membresía hoy. */
export interface FiltrosAsistencias {
  /** Varios separados por comas ("" = todos). */
  plan: string;
  estado: string;
}

/** Una fila del detalle de asistencias: un socio que vino en el rango. */
export interface FilaAsistencias {
  identificador: string;
  socio: string;
  dni: string;
  plan: string;
  sede: string;
  asistencias: number;
  /** "18/11/2026 07:42" */
  ultima: string;
  /** Días que vino ÷ días del rango con membresía vigente (0–100). */
  tasa: number;
}

export interface DetalleAsistencias {
  filas: FilaAsistencias[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

/** Asistencias por franja horaria (filas) y día de la semana (columnas). */
export interface MapaHorario {
  franjas: string[];
  dias: string[];
  valores: number[][];
}

export interface TarjetaReporte {
  etiqueta: string;
  valor: number;
  /** Ya formateado por el back: "S/ 1,250.00", "67%". */
  texto: string;
  variacion: number | null;
  detalle: string;
}

/** Filas ya en texto: la pantalla solo las muestra. */
export interface TablaReporte {
  titulo: string;
  columnas: { titulo: string; tipo: "texto" | "numero" | "soles" | "fecha" | "fecha_hora" | "porcentaje" }[];
  filas: string[][];
  total: number;
  pagina?: number;
  paginas?: number;
  por_pagina?: number;
  desde?: number;
  hasta?: number;
}

export interface Agrupado {
  nombre: string;
  cantidad: number;
  ingresos: number;
  ingresos_texto: string;
}

/** Cada pestaña trae sus tarjetas y, según cuál sea, sus gráficas y tablas. */
export interface DatosReporte {
  tarjetas: TarjetaReporte[];
  rango: { desde: string; hasta: string; texto: string };
  tabla?: TablaReporte;
  tablas?: TablaReporte[];
  // Resumen
  evolucion?: { etiquetas: string[]; socios_nuevos: number[]; membresias: number[]; ingresos: number[] };
  planes?: { plan: string; total: number; porcentaje: number }[];
  por_sede?: { sede: string; total: number }[] | Agrupado[];
  estado_membresias?: { estado: string; total: number }[];
  // Socios
  por_plan?: { plan: string; total: number }[] | Agrupado[];
  // Ventas
  ingresos?: { etiquetas: string[]; valores: number[] };
  // Asistencias
  evolucion_asistencias?: { etiquetas: string[]; asistencias: number[]; socios: number[] };
  por_dia_semana?: { nombre: string; total: number }[];
  asistencias_por_plan?: { plan: string; total: number; porcentaje: number }[];
  mapa_horario?: MapaHorario;
  /** Solo con "Todas las sedes". */
  asistencias_por_sede?: { nombre: string; total: number }[];
  detalle_asistencias?: DetalleAsistencias;
  // Actividad y Personal
  por_modulo?: { nombre: string; total: number }[];
  por_persona?: { nombre: string; total: number }[];
  /** Actividad: quienes hicieron algo en el rango (o en el registro), para el filtro. */
  responsables?: Opcion[];
  /** Actividad: el registro cuyo historial se ve, con su nombre y cuántos cambios tiene en la bitácora. */
  registro?: { identificador: string; nombre: string; cambios: number } | null;
  por_rol?: { nombre: string; total: number }[];
  por_estado?: { nombre: string; total: number }[];
  // Instalaciones
  maquinas_por_sede?: { sede: string; operativas: number; mantenimiento: number; fuera_servicio: number }[];
  socios_por_sede?: { nombre: string; total: number }[];
}

export interface ReporteGenerado {
  identificador: string;
  tipo: TipoReporte;
  tipo_texto: string;
  formato: FormatoReporte;
  formato_texto: string;
  nombre: string;
  rango_texto: string;
  sede: string;
  tamano_texto: string;
  generado_por: string;
  fecha: string;
}

export interface PaginaDescargas {
  resultados: ReporteGenerado[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}
