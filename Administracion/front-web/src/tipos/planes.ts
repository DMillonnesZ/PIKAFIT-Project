/** Contrato de la API del catálogo de planes (back: planes/api/serializers.py y planes/aplicacion/estadisticas.py). */

export type UnidadDuracion = "dias" | "meses";

/** Color de la tarjeta del plan (el panel y la app la dibujan igual). */
export type TemaPlan = "claro" | "azul" | "oscuro" | "verde" | "morado" | "naranja";

export interface Plan {
  identificador: string;
  nombre: string;
  descripcion: string;
  duracion: number;
  unidad_duracion: UnidadDuracion;
  /** "1 día", "3 meses", "1 año": lo arma el back. */
  duracion_texto: string;
  /** Lo que va tras el precio: "mes", "día", "3 meses", "año". */
  periodo_texto: string;
  /** Código del tipo (mensual, anual, diario…) y su texto ("Mensual", "Pase diario"…). */
  tipo: string;
  tipo_texto: string;
  /** Decimal en texto: "120.00". */
  precio: string;
  /** "S/ 120.00": lo arma el back. */
  precio_texto: string;
  beneficios: string[];
  /** Imagen de fondo de la tarjeta. */
  foto_url: string | null;
  /** Icono de la tarjeta (con fondo transparente). */
  icono_url: string | null;
  tema: TemaPlan;
  /** Etiqueta arriba de la tarjeta ("Más popular"); vacía: sin etiqueta. */
  insignia: string;
  /** Frase al pie de la tarjeta. */
  nota: string;
  activo: boolean;
  /** Socios con membresía vigente o por iniciar en este plan (de tu sede si eres administrador de sede). */
  socios: number;
  fecha_creacion: string;
}

/** Número con su variación (% frente al mes anterior; null si no hay con qué comparar). */
export interface NumeroDelMes {
  total: number;
  variacion: number | null;
}

export type EstadoSuscripcion = "vigente" | "vencida" | "por_iniciar";

/** Una membresía vendida del plan (alta o renovación). */
export interface Suscripcion {
  fecha_registro: string;
  socio: { identificador: string | null; nombre: string };
  sede: string;
  fecha_inicio: string;
  fecha_fin: string;
  tipo: "alta" | "renovacion";
  tipo_texto: string;
  precio_texto: string;
  estado: EstadoSuscripcion;
  estado_texto: string;
}

export interface EstadisticasPlan {
  suscripciones_activas: NumeroDelMes;
  nuevas_mes: NumeroDelMes;
  renovaciones_mes: NumeroDelMes;
  /** Membresías del plan que vencieron este mes y el socio no renovó. */
  vencidas_mes: NumeroDelMes;
  /** Últimos 30 días, día por día. */
  rendimiento: {
    etiquetas: string[];
    nuevas: number[];
    renovaciones: number[];
    vencidas: number[];
    totales: { nuevas: number; renovaciones: number; vencidas: number };
  };
}

/** Detalle (y respuesta de cada cambio): con sus números, sus últimas suscripciones y algunos de sus socios. */
export interface DetallePlan extends Plan {
  estadisticas: EstadisticasPlan;
  ultimas_suscripciones: Suscripcion[];
  /** Hasta 12 socios con el plan vigente, los más recientes primero (el total es socios). */
  socios_muestra: { identificador: string; nombre: string }[];
}

export interface PaginaSuscripciones {
  resultados: Suscripcion[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  desde: number;
  hasta: number;
}

export interface OpcionTipo {
  valor: string;
  texto: string;
}

export interface ResumenPlanes {
  total_planes: number;
  planes_activos: number;
  suscripciones_activas: NumeroDelMes;
  nuevas_mes: NumeroDelMes;
  /** % de las membresías vencidas en los últimos 30 días que el socio renovó; variación en puntos porcentuales. */
  tasa_renovacion: { porcentaje: number | null; variacion_pp: number | null };
  /** Tipos de plan que hay en el catálogo (para el filtro). */
  tipos: OpcionTipo[];
}

/** Filtros de la lista; vacío = sin filtrar. */
export interface FiltrosPlanes {
  busqueda: string;
  estado: "" | "activo" | "inactivo";
  tipo: string;
}

export interface DatosPlan {
  nombre: string;
  descripcion: string;
  duracion: number;
  unidad_duracion: UnidadDuracion;
  /** Se envía como texto ("120" o "99.90"): el back lo valida y lo redondea. */
  precio: string;
  beneficios: string[];
  tema: TemaPlan;
  insignia: string;
  nota: string;
}

export type PeticionEditarPlan = Partial<DatosPlan>;

export interface EventoHistorialPlan {
  fecha: string;
  responsable: string;
  accion: string;
}
