import type { Administrador, SedeDeCuenta } from "@/tipos/autenticacion";

/**
 * Administrador del gimnasio con acceso a todo el panel (sede principal o sin sede).
 * Solo decide qué se muestra: el back vuelve a calcular el alcance en cada petición.
 */
export function esGeneral(administrador: Administrador | null): boolean {
  return administrador?.organizacion.tipo === "gimnasio" && administrador.organizacion.alcance === "general";
}

/** Sede asignada al administrador del gimnasio (null si no tiene o es de clínica). */
export function sedeDe(administrador: Administrador | null): SedeDeCuenta | null {
  return administrador?.organizacion.tipo === "gimnasio" ? administrador.organizacion.sede : null;
}
