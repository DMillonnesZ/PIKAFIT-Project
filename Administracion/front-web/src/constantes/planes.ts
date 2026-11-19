import type { TemaPlan, UnidadDuracion } from "@/tipos/planes";

/** Los mismos límites que valida el back (planes/api/serializers.py). */
export const MAXIMO_BENEFICIOS = 12;
export const LARGO_BENEFICIO = 80;
export const MAXIMOS_DURACION: Record<UnidadDuracion, number> = { dias: 90, meses: 36 };

/** Colores de la tarjeta: el texto del selector y la muestra del círculo. */
export const TEMAS_PLAN: { valor: TemaPlan; texto: string; muestra: string }[] = [
  { valor: "claro", texto: "Claro", muestra: "#f3f5f9" },
  { valor: "azul", texto: "Azul", muestra: "#2f6fe4" },
  { valor: "oscuro", texto: "Oscuro", muestra: "#0f1b2d" },
  { valor: "verde", texto: "Verde", muestra: "#22a55b" },
  { valor: "morado", texto: "Morado", muestra: "#6d4adf" },
  { valor: "naranja", texto: "Naranja", muestra: "#f47b2a" },
];
export const LARGO_INSIGNIA = 20;
export const LARGO_NOTA = 80;

export const OPCIONES_UNIDAD: { valor: UnidadDuracion; texto: string }[] = [
  { valor: "meses", texto: "Meses" },
  { valor: "dias", texto: "Días" },
];
