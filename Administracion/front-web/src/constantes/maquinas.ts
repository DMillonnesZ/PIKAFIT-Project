import type { FiltrosMaquinas } from "@/tipos/maquinas";

export const FILTROS_VACIOS: FiltrosMaquinas = { busqueda: "", sede: "", estado: "", categoria: "" };

/** "Mostrar por" de la grilla (los mismos que acepta el back). */
export const TAMANOS_PAGINA = [6, 12, 24] as const;
