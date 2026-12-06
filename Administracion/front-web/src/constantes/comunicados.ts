import type { FiltrosComunicados } from "@/tipos/comunicados";

/** El periodo arranca en "Últimos 30 días", como en el diseño. */
export const FILTROS_VACIOS: FiltrosComunicados = { busqueda: "", estado: "", periodo: "30", sede: "" };

/** "Mostrar por" de la lista (los mismos que acepta el back). */
export const TAMANOS_PAGINA = [10, 20, 50] as const;

export const LARGO_TITULO = 80;
export const LARGO_MENSAJE = 1000;

export const CONSEJOS = [
  "Mantén los mensajes cortos: lo importante, en la primera línea.",
  "Usa títulos claros que digan de qué se trata.",
  "Agrega una imagen para promociones y eventos.",
  "Programa los avisos con anticipación y ponles fecha de fin.",
] as const;
