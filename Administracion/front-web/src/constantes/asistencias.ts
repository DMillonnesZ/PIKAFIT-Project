import type { FiltrosMovimientos, OpcionRango } from "@/tipos/asistencias";

/** Rangos del historial (el back acepta además los de los reportes). */
export const RANGOS_HISTORIAL: readonly OpcionRango[] = [
  { valor: "hoy", texto: "Hoy" },
  { valor: "ayer", texto: "Ayer" },
  { valor: "7_dias", texto: "Últimos 7 días" },
  { valor: "30_dias", texto: "Últimos 30 días" },
  { valor: "mes", texto: "Este mes" },
  { valor: "mes_anterior", texto: "Mes anterior" },
  { valor: "personalizado", texto: "Personalizado" },
];

/** "Últimas asistencias" bajo el escáner. */
export const RANGOS_ULTIMAS: readonly OpcionRango[] = RANGOS_HISTORIAL.slice(0, 3);

export const FILTROS_HISTORIAL_VACIOS: FiltrosMovimientos = {
  rango: { rango: "7_dias", desde: "", hasta: "" }, // al entrar se ve la última semana (hoy puede estar vacío)
  sede: "",
  tipo: "",
  busqueda: "",
};

export const OPCIONES_TIPO = [
  { valor: "ingreso", texto: "Ingreso" },
  { valor: "salida", texto: "Salida" },
] as const;

export const TAMANOS_HISTORIAL = [10, 20, 50] as const;
export const FILAS_ULTIMAS = 10;
