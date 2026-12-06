/** Contrato de la API de comunicados (back: comunicados/api/serializers.py y comunicados/aplicacion/services.py). */

export type TipoComunicado = "aviso" | "promocion" | "evento" | "mantenimiento";
/** Lo calcula el back con las fechas: no se envía. */
export type EstadoComunicado = "borrador" | "programado" | "publicado" | "finalizado" | "archivado";
/** Qué hacer al guardar desde el formulario. */
export type AccionPublicacion = "publicar" | "programar" | "borrador";

export interface Opcion {
  valor: string;
  texto: string;
}

export interface Comunicado {
  identificador: string;
  titulo: string;
  mensaje: string;
  tipo: TipoComunicado;
  tipo_texto: string;
  estado: EstadoComunicado;
  estado_texto: string;
  sede: { identificador: string; nombre: string } | null;
  /** "Todas las sedes" o el nombre de la sede. */
  destino: string;
  foto_url: string | null;
  notificar: boolean;
  notificacion_enviada: boolean;
  fecha_publicacion: string | null;
  visible_hasta: string | null;
  fecha_creacion: string;
  autor: string;
  /** Un administrador de sede ve los de la administración general, pero no los cambia. */
  editable: boolean;
}

export interface PaginaComunicados {
  resultados: Comunicado[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

export interface FiltrosComunicados {
  busqueda: string;
  /** Estado y sede: varios separados por comas; "" = todos. */
  estado: string;
  /** "7", "30", "90" o "" (todo). */
  periodo: string;
  /** Solo la administración general filtra por sede. */
  sede: string;
}

export interface EventoComunicado {
  fecha: string;
  responsable: string;
  accion: string;
}

export interface ResumenComunicados {
  /** Todos los de su alcance: con 0, la pantalla muestra "Aún no hay comunicados". */
  total: number;
  total_mes: number;
  publicados: number;
  borradores: number;
  programados: number;
  actividad: EventoComunicado[];
  opciones: {
    tipos: Opcion[];
    estados: Opcion[];
    periodos: Opcion[];
  };
}

export interface PeticionComunicado {
  titulo?: string;
  mensaje?: string;
  tipo?: TipoComunicado;
  /** Vacío: todas las sedes (solo la administración general). */
  sede?: string;
  accion?: AccionPublicacion;
  fecha_programada?: string | null;
  visible_hasta?: string | null;
  notificar?: boolean;
}
