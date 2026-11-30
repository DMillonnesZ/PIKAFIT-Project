/**
 * Contratos de la API de clínicas del socio (back de Usuario: clinica/infrastructure/web/dto).
 * Los nombres van en snake_case, igual que el JSON del back. Los textos (mensaje, distancia_texto…) ya vienen
 * listos para mostrar.
 */

/** Desde dónde se midieron las distancias: el GPS, la sede del socio o ninguno. */
export type OrigenClinicas = "ubicacion" | "sede" | "sin_ubicacion";

export interface ClinicaResumen {
  identificador: string;
  nombre: string;
  direccion: string;
  distrito: string;
  latitud?: number;
  longitud?: number;
  distancia_km?: number;
  distancia_texto?: string;
  horario_resumen: string;
  abierta_ahora: boolean;
  foto_url?: string;
}

export interface ClinicasCercanas {
  origen: OrigenClinicas;
  radio_km: number;
  mensaje: string;
  clinicas: ClinicaResumen[];
}

export interface DiaHorario {
  dia: string;
  nombre: string;
  abierto: boolean;
  apertura?: string;
  cierre?: string;
}

export interface DetalleClinica {
  identificador: string;
  nombre: string;
  descripcion: string;
  direccion: string;
  distrito: string;
  provincia: string;
  departamento: string;
  latitud?: number;
  longitud?: number;
  telefono?: string;
  correo: string;
  foto_url?: string;
  horario: DiaHorario[];
  horario_resumen: string;
  abierta_ahora: boolean;
  guia: string[];
  mapa_url: string;
  distancia_km?: number;
  distancia_texto?: string;
}

// Cómo llegar
export type ModoViaje = "auto" | "transporte" | "pie";

/** Ícono de cada indicación: lo elige el back según la maniobra. */
export type IconoIndicacion =
  | "salida"
  | "recto"
  | "derecha"
  | "izquierda"
  | "vuelta"
  | "ovalo"
  | "llegada"
  | "bus"
  | "caminar";

export interface Indicacion {
  texto: string;
  distancia_texto?: string;
  icono: IconoIndicacion | (string & {});
}

export interface OpcionRuta {
  modo: ModoViaje;
  nombre: string;
  disponible: boolean;
  duracion_texto?: string;
  distancia_texto?: string;
  /** Puntos [latitud, longitud] para dibujar la ruta. */
  trazo: [number, number][];
  indicaciones: Indicacion[];
  mapa_url: string;
  mensaje?: string;
}

export interface PuntoRuta {
  nombre: string;
  direccion?: string;
  latitud: number;
  longitud: number;
}

export interface ComoLlegar {
  origen: "ubicacion" | "sede";
  desde: PuntoRuta;
  hasta: PuntoRuta;
  mensaje: string;
  opciones: OpcionRuta[];
}

// Atención en la clínica
export interface Atencion {
  codigo: string;
  clinica: { identificador?: string; nombre: string };
  estado: "pendiente" | "atendida";
  creada_en: string;
  vence_en: string;
  atendida_en?: string;
  mensaje: string;
  /** Solo si se envió la ubicación: el socio ya está en la clínica. */
  en_la_clinica?: boolean;
}
