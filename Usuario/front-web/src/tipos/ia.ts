/** Contrato de "Rutina de hoy" y del Coach IA (back de Usuario: RecomendacionResponse y CoachResponse). */

export type Objetivo = "perdida_grasa" | "hipertrofia" | "movilidad" | "rehabilitacion" | "fuerza";

export interface RutinaAnalizada {
  codigo: string;
  nombre: string;
  descripcion?: string;
  objetivo: Objetivo;
  objetivo_texto: string;
  nivel: string;
  nivel_texto: string;
  duracion_minutos: number;
  ejercicios: number;
  portada_url?: string;
  portada_tipo?: TipoMedio;
  /** La IA la recomienda en su último análisis (las que restringe por su salud no llegan). */
  estado?: "recomendada";
  /** Por qué la IA la recomienda. */
  motivo?: string;
}

export type TipoMedio = "foto" | "gif" | "video";

/** Las rutinas que el panel publica para su sede (back: CatalogoResponse). */
export interface CatalogoRutinas {
  /** Ya analizó sus resultados: las rutinas traen estado. */
  analizada: boolean;
  rutinas: RutinaAnalizada[];
}

export interface EjercicioRutina {
  nombre: string;
  maquina?: string;
  maquina_foto_url?: string;
  series: number;
  repeticiones: string;
  descanso_segundos: number;
  medio_url?: string;
  medio_tipo?: TipoMedio;
}

/** Una rutina con sus ejercicios (back: RutinaDetalleResponse). */
export interface RutinaDetalle extends Omit<RutinaAnalizada, "ejercicios"> {
  ejercicios: EjercicioRutina[];
}

export interface Recomendacion {
  /** La IA está configurada en el servidor. */
  disponible: boolean;
  con_resultados: boolean;
  /** Cambió sus resultados después del último análisis. */
  desactualizada: boolean;
  /** Sin análisis todavía, no vienen los campos de abajo. */
  resumen?: string;
  cuidados?: string[];
  objetivo?: Objetivo;
  objetivo_texto?: string;
  generada_en?: string;
  recomendadas?: RutinaAnalizada[];
}

export interface MensajeCoach {
  rol: "socio" | "coach";
  texto: string;
  /** Nombres de las fotos o PDF que adjuntó (los archivos no se guardan). */
  adjuntos?: string[];
  /** Lo dictó por voz. */
  audio?: boolean;
}
