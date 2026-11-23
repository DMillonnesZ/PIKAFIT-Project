import { GRUPOS_MENU } from "@/constantes/menu";
import type { Administrador } from "@/tipos/autenticacion";
import { esGeneral } from "@/utils/alcance";
import { RUTAS } from "./rutas";

/** Zona del panel según la organización de la cuenta: el gimnasio usa /panel y las clínicas /clinica. */
export type Zona = "gimnasio" | "clinica";

export function zonaDe(administrador: Administrador): Zona {
  return administrador.organizacion.tipo === "clinica" ? "clinica" : "gimnasio";
}

/** Página de inicio de la cuenta: a donde entra al iniciar sesión y a donde vuelve si abre una ruta de otra zona. */
export function inicioDe(administrador: Administrador | null): string {
  if (!administrador) return RUTAS.acceso;
  return zonaDe(administrador) === "clinica" ? RUTAS.clinica : RUTAS.panel;
}

/**
 * true si la cuenta puede abrir esa página (mismo rol y alcance que su opción del menú).
 * Sirve para no mandar a una cuenta a una página que no es suya (p. ej. la que dejó abierta otra cuenta).
 * Solo decide a dónde ir: el back vuelve a validar el rol en cada petición.
 */
export function puedeVer(ruta: string, administrador: Administrador | null): boolean {
  if (!administrador) return false;
  const limpia = ruta.length > 1 ? ruta.replace(/\/+$/, "") : ruta; // "/panel/socios/" es la misma página
  const opcion = GRUPOS_MENU.flatMap((grupo) => grupo.opciones).find((actual) => actual.ruta === limpia);
  if (!opcion) return false;
  return opcion.roles.includes(administrador.rol) && (!opcion.soloGeneral || esGeneral(administrador));
}
