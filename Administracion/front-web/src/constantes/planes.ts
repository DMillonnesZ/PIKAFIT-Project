import type { UnidadDuracion } from "@/tipos/planes";

/** Los mismos límites que valida el back (planes/api/serializers.py). */
export const MAXIMO_BENEFICIOS = 12;
export const LARGO_BENEFICIO = 80;
export const MAXIMOS_DURACION: Record<UnidadDuracion, number> = { dias: 90, meses: 36 };

export const OPCIONES_UNIDAD: { valor: UnidadDuracion; texto: string }[] = [
  { valor: "meses", texto: "Meses" },
  { valor: "dias", texto: "Días" },
];
