import type { Rol } from "@/tipos/autenticacion";

/** Nombre visible de cada rol (los mismos textos que cuenta/dominio/roles.py del back). */
export const NOMBRES_ROL: Record<Rol, string> = {
  administrador_gimnasio: "Administrador del gimnasio",
  administrador_clinica: "Administrador de la clínica",
  recepcionista_clinica: "Recepcionista de la clínica",
};
/** Todos los roles del personal: para las opciones que ve cualquier cuenta. */
export const TODOS_LOS_ROLES = Object.keys(NOMBRES_ROL) as Rol[];


/** Personal de las clínicas afiliadas (mismo grupo que ROLES_CLINICA del back). */
export const ROLES_CLINICA: readonly Rol[] = ["administrador_clinica", "recepcionista_clinica"];
