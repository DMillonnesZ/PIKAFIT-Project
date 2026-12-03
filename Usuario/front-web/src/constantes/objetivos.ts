import type { Objetivo } from "@/tipos/ia";

/** Los objetivos de entrenamiento (los mismos del catálogo de rutinas y del perfil), con su texto. */
export const OBJETIVOS: { valor: Objetivo; texto: string }[] = [
  { valor: "perdida_grasa", texto: "Pérdida de grasa" },
  { valor: "hipertrofia", texto: "Hipertrofia" },
  { valor: "fuerza", texto: "Fuerza" },
  { valor: "movilidad", texto: "Movilidad" },
  { valor: "rehabilitacion", texto: "Rehabilitación" },
];

export function textoObjetivo(objetivo?: string | null): string | undefined {
  return OBJETIVOS.find((opcion) => opcion.valor === objetivo)?.texto;
}
