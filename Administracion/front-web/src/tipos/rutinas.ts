/** Contrato de la API del catálogo de rutinas (back: rutinas/api/serializers.py y rutinas/aplicacion/services.py). */
import type { Opcion } from "./maquinas";

export type ObjetivoRutina =
  "perdida_grasa" | "hipertrofia" | "movilidad" | "rehabilitacion" | "fuerza";
export type NivelRutina = "principiante" | "intermedio" | "avanzado";
/** Quién hace el ejercicio en el video generado con IA. */
export type PersonaVideo = "mujer" | "hombre";

export interface PedidoVideo {
  persona: PersonaVideo;
  indicaciones: string;
  /** Parte de la foto de la máquina (si tiene). */
  usar_foto: boolean;
}

/** La foto y el GIF se muestran como imagen; el video se reproduce en bucle y sin sonido. */
export interface Medio {
  url: string;
  tipo: "gif" | "video" | "foto";
}

export interface EjercicioRutina {
  clave: string;
  nombre: string;
  /** null si la máquina se dio de baja. */
  maquina: {
    identificador: string;
    nombre: string;
    estado_texto: string;
    disponible: boolean;
    /** Tiene foto: el video con IA puede partir de ella. */
    con_foto: boolean;
  } | null;
  series: number;
  repeticiones: string;
  descanso_segundos: number;
  medio: Medio | null;
  /** Video pedido a la IA que aún no llega. */
  generando: boolean;
  error_generacion: string;
}

export interface Rutina {
  identificador: string;
  nombre: string;
  descripcion: string;
  objetivo: ObjetivoRutina;
  objetivo_texto: string;
  nivel: NivelRutina;
  nivel_texto: string;
  duracion_minutos: number;
  sede: { identificador: string; nombre: string } | null;
  destacada: boolean;
  /** La cuenta puede cambiarla (su sede o gerencia general). */
  editable: boolean;
  mia: boolean;
  /** La imagen de la tarjeta: la portada propia o, si no tiene, el primer GIF o video de sus ejercicios. */
  portada: Medio | null;
  /** El GIF o video propio de la rutina y su video con IA. */
  portada_rutina: { medio: Medio | null; generando: boolean; error_generacion: string };
  generando: boolean;
  ejercicios: EjercicioRutina[];
  fecha_creacion: string;
}

export interface PaginaRutinas {
  resultados: Rutina[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

export interface FiltrosRutinas {
  busqueda: string;
  /** Varios separados por comas. */
  objetivo: string;
  nivel: string;
  sede: string;
}

export interface Atajo {
  clave: "objetivo" | "nivel";
  valor: string;
  texto: string;
}

export interface ResumenRutinas {
  total: number;
  mias: number;
  puede_destacar: boolean;
  /** El back tiene la clave del generador de videos: se ofrece "Generar con IA". */
  generacion_ia: boolean;
  opciones: {
    objetivos: Opcion[];
    niveles: Opcion[];
    atajos: Atajo[];
    maximo_ejercicios: number;
    maximo_medio_mb: number;
  };
}

export interface MaquinaParaEjercicio extends Opcion {
  disponible: boolean;
  /** Tiene foto: el video con IA puede partir de ella. */
  con_foto: boolean;
}

export interface PeticionEjercicio {
  /** Vacía: ejercicio nuevo; la de uno existente conserva su foto, GIF o video. */
  clave?: string;
  nombre: string;
  maquina: string;
  series: number;
  repeticiones: string;
  descanso_segundos: number;
}

export interface PeticionRutina {
  nombre: string;
  descripcion: string;
  objetivo: ObjetivoRutina;
  nivel: NivelRutina;
  duracion_minutos: number;
  sede?: string;
  ejercicios: PeticionEjercicio[];
}

/** Perfil de ejemplo para probar la clasificación (no son datos de un socio). */
export interface PerfilClasificacion {
  objetivo: ObjetivoRutina;
  imc: number;
  masa_muscular: number;
  movilidad_limitada: boolean;
  molestias: boolean;
}

export interface Indicador {
  clave: string;
  titulo: string;
  valor: string;
  detalle: string;
  /** 0 a 100. */
  barra: number;
  tono: "bien" | "atencion";
}

export interface Clasificacion {
  perfil: PerfilClasificacion & { nivel_sugerido: string; indicadores: Indicador[] };
  recomendadas: { rutina: Rutina; coincidencia: number }[];
}
