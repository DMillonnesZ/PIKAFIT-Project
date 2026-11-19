/**
 * Contrato de GET /panel/resumen (back: panel/aplicacion/services.py). Solo para el administrador del gimnasio.
 * Cada bloque llega en null mientras su módulo no exista: la tarjeta se muestra vacía.
 */

export interface EventoActividad {
  fecha: string;
  responsable: string;
  accion: string;
}

/** Tarjeta de indicador: total, % frente al mes anterior y los últimos valores para la minigráfica. */
export interface Indicador {
  total: number;
  variacion: number | null;
  serie: number[];
}

export type Periodo = "30_dias" | "3_meses" | "1_anio";

/** Gráfica de líneas: una etiqueta por punto (día, semana o mes según el periodo). */
export interface SerieMembresias {
  etiquetas: string[];
  nuevas: number[];
  vencidas: number[];
}

/** Cada conteo llega en null mientras su módulo no exista. */
export interface Estadisticas {
  sedes_activas: number | null;
  clinicas_afiliadas: number | null;
  maquinas_mantenimiento: number | null;
  planes_activos: number | null;
}

export interface EstadoMembresias {
  activas: number;
  por_vencer: number;
  vencidas: number;
}

export interface Vencimiento {
  /** Para abrir su detalle en Socios. */
  identificador: string;
  socio: string;
  plan: string;
  dias_restantes: number;
}

export interface Comunicado {
  titulo: string;
  resumen: string;
  fecha: string;
}

export interface ResumenGimnasio {
  actividad_reciente: EventoActividad[];
  socios: Indicador | null;
  membresias_activas: Indicador | null;
  maquinas: Indicador | null;
  evolucion_membresias: Record<Periodo, SerieMembresias> | null;
  estadisticas: Estadisticas | null;
  estado_membresias: EstadoMembresias | null;
  proximos_vencimientos: Vencimiento[] | null;
  comunicados: Comunicado[] | null;
}
