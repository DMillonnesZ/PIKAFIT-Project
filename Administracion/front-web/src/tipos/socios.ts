/** Contrato de la API de socios y membresías (back: socios/api/serializers.py). */

/** Lo calcula el back con la cuenta y las fechas de la membresía actual. */
export type EstadoSocio = "vigente" | "por_vencer" | "vencida" | "por_iniciar" | "inactivo";

export interface ReferenciaPlan {
  /** null si el plan se eliminó (la membresía conserva su nombre). */
  identificador: string | null;
  nombre: string;
}

export interface MembresiaActual {
  plan: ReferenciaPlan;
  /** "AAAA-MM-DD" */
  fecha_inicio: string;
  fecha_fin: string;
  /** Negativo si ya venció. */
  dias_restantes: number;
}

export interface Socio {
  identificador: string;
  nombres: string;
  apellidos: string;
  nombre_completo: string;
  dni: string;
  /** Cuenta de Google con la que entra a la app. */
  correo: string;
  telefono: string;
  sede: { identificador: string; nombre: string } | null;
  membresia: MembresiaActual;
  estado: EstadoSocio;
  /** "Vence en 5 días", "Venció el 10/11/2026"…: lo arma el back. */
  estado_detalle: string;
  activo: boolean;
  fecha_alta: string;
  /** null: aún no registra asistencias. */
  ultima_asistencia: string | null;
  /** "Vino hoy", "Vino hace 5 días", "Aún no registra asistencias": lo arma el back. */
  asistencia_detalle: string;
  /** Lleva más días sin venir que el parámetro "Inactividad del socio" (aparte del estado). */
  sin_asistir: boolean;
}

export interface Membresia {
  plan: string;
  precio: string;
  precio_texto: string;
  duracion_texto: string;
  fecha_inicio: string;
  fecha_fin: string;
  tipo: "alta" | "renovacion";
  tipo_texto: string;
  registrada_por: string;
  fecha_registro: string;
}

/** Detalle (y respuesta de cada cambio): con el historial y desde cuándo empezaría una renovación. */
export interface DetalleSocio extends Socio {
  membresias: Membresia[];
  renovacion_inicio: string;
}

export interface PaginaSocios {
  resultados: Socio[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  /** Rango que se muestra: "Mostrando 1–10 de 248". */
  desde: number;
  hasta: number;
}

/** Filtros de la lista; vacío = sin filtrar. Las fechas van como "AAAA-MM-DD". */
export interface FiltrosSocios {
  busqueda: string;
  estado: EstadoSocio | "";
  plan: string;
  sede: string;
  /** "sin_asistir": los que llevan más días sin venir que el parámetro de inactividad. */
  asistencia: "sin_asistir" | "";
  alta_desde: string;
  alta_hasta: string;
}

export interface DatosPersonalesSocio {
  nombres: string;
  apellidos: string;
  dni: string;
  correo: string;
  telefono: string;
}

export interface PeticionCrearSocio extends DatosPersonalesSocio {
  /** Vacía para un administrador de sede: el back usa la suya. */
  sede: string;
  plan: string;
  fecha_inicio: string;
  /** null: el back la calcula con la duración del plan. */
  fecha_fin: string | null;
}

export type PeticionEditarSocio = Partial<DatosPersonalesSocio & { sede: string }>;

export interface PeticionRenovar {
  plan: string;
  /** null: el back usa el día siguiente al fin actual o, si ya venció, hoy. */
  fecha_inicio: string | null;
  fecha_fin: string | null;
}

/** Tarjeta con total, variación (% frente al mes anterior, null sin datos) y minigráfica. */
export interface NumeroConVariacion {
  total: number;
  variacion: number | null;
  serie: number[];
}

export interface TarjetasSocios {
  socios_totales: NumeroConVariacion;
  nuevos_mes: NumeroConVariacion;
  activos: { total: number; porcentaje: number; serie: number[] };
  ingresos_mes: { total: string; total_texto: string; variacion: number | null; serie: number[] };
}
