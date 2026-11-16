/** Contrato de la API de reportes (back: reportes/aplicacion/services.py y datos.py, y reportes/api/serializers.py). */

export type TipoReporte = "resumen" | "socios" | "ventas" | "actividad" | "personal" | "instalaciones";
export type FormatoReporte = "xlsx" | "pdf";
export type ClaveRango = "7_dias" | "30_dias" | "90_dias" | "mes" | "mes_anterior" | "anio" | "personalizado";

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
}

/** Rango elegido; desde y hasta ("2026-11-01") solo con "personalizado". */
export interface FiltroRango {
  rango: ClaveRango;
  desde: string;
  hasta: string;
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
  // Actividad y Personal
  por_modulo?: { nombre: string; total: number }[];
  por_persona?: { nombre: string; total: number }[];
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
