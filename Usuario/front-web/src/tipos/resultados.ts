/** Contrato de "Mis resultados" (back de Usuario: MisResultadosResponse). */

export interface ArchivoResultado {
  codigo: string;
  nombre: string;
  tamano_bytes: number;
  tamano_texto: string;
  subido_en: string;
}

export interface MisResultados {
  estado: "pendiente" | "vigente" | "vencido";
  vigente_hasta?: string;
  /** Texto listo para mostrar: "Tus resultados están vigentes hasta el 3 de marzo de 2027." */
  mensaje: string;
  maximo_archivos: number;
  tamano_maximo_mb: number;
  archivos: ArchivoResultado[];
}
