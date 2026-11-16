/** Contrato de la API de máquinas (back: maquinas/api/serializers.py y maquinas/aplicacion/services.py). */

/** Solo "operativa" está disponible para el socio y para las rutinas; las otras dos no se ofrecen. */
export type EstadoMaquina = "operativa" | "mantenimiento" | "fuera_servicio";
/** Fijo en el back: la rutina descarta las de alto impacto si el socio reporta molestias. */
export type ImpactoMaquina = "bajo" | "moderado" | "alto";

export interface Opcion {
  valor: string;
  texto: string;
  descripcion?: string;
  /** Solo en el catálogo: una desactivada no se ofrece en máquinas nuevas. */
  activa?: boolean;
}

/** Categoría o grupo muscular asignado a una máquina. */
export interface Referencia {
  identificador: string;
  nombre: string;
}

export interface Maquina {
  identificador: string;
  nombre: string;
  codigo_equipo: string;
  numero_serie: string;
  marca: string;
  categoria: Referencia | null;
  /** De 1 a 5. */
  grupos_musculares: Referencia[];
  impacto: ImpactoMaquina;
  impacto_texto: string;
  estado: EstadoMaquina;
  estado_texto: string;
  disponible: boolean;
  sede: { identificador: string; nombre: string } | null;
  foto_url: string | null;
  fecha_estado: string;
  fecha_creacion: string;
}

export interface PaginaMaquinas {
  resultados: Maquina[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

export interface FiltrosMaquinas {
  busqueda: string;
  /** Solo la administración general filtra por sede. */
  sede: string;
  estado: EstadoMaquina | "";
  /** Identificador de la categoría del catálogo. */
  categoria: string;
}

export interface EstadoResumen {
  valor: EstadoMaquina;
  texto: string;
  total: number;
  porcentaje: number;
}

export interface ResumenMaquinas {
  total: number;
  /** "En todas las sedes" o "En PikaFit Surco". */
  alcance: string;
  estados: EstadoResumen[];
  opciones: {
    categorias: Opcion[];
    grupos_musculares: Opcion[];
    impactos: Opcion[];
    estados: Opcion[];
    maximo_grupos: number;
  };
}

/** categoria y grupos: identificadores del catálogo. */
export interface DatosMaquina {
  nombre: string;
  codigo_equipo: string;
  numero_serie: string;
  marca: string;
  categoria: string;
  grupos_musculares: string[];
  impacto: ImpactoMaquina;
}

/** Alta: la sede solo la manda la administración general; el estado inicial es opcional (operativa). */
export interface PeticionCrearMaquina extends DatosMaquina {
  sede?: string;
  estado?: EstadoMaquina;
}

export type PeticionEditarMaquina = Partial<DatosMaquina & { sede: string }>;

export interface EventoHistorialMaquina {
  fecha: string;
  responsable: string;
  accion: string;
}

/** Catálogo editable por la administración general. */
export type TipoOpcion = "categoria" | "grupo_muscular";

export interface OpcionCatalogo {
  identificador: string;
  nombre: string;
  descripcion: string;
  activa: boolean;
  /** Máquinas que la usan: con alguna, no se elimina (se desactiva). */
  en_uso: number;
}

export interface CatalogoMaquinas {
  categorias: OpcionCatalogo[];
  grupos_musculares: OpcionCatalogo[];
}

export interface PeticionOpcion {
  nombre?: string;
  descripcion?: string;
  activa?: boolean;
}
