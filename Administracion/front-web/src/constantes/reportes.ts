import type { FiltrosActividad, FiltrosAsistencias } from "@/tipos/reportes";

/** Pestaña Asistencias sin filtros: todos los planes y todos los estados. */
export const FILTROS_ASISTENCIAS_VACIOS: FiltrosAsistencias = { plan: "", estado: "" };

/** Pestaña Actividad sin filtros: toda la bitácora del rango. */
export const FILTROS_ACTIVIDAD_VACIOS: FiltrosActividad = { modulo: "", accion: "", responsable: "", registro: "" };
