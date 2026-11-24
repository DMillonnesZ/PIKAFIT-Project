import type { Rol } from "@/tipos/autenticacion";
import type { Cargo } from "@/tipos/personal";

/** Nombre visible de cada cargo (los mismos textos que Cargo en cuenta/dominio/roles.py del back). */
export const NOMBRES_CARGO: Record<Cargo, string> = {
  gerente_general: "Gerente general",
  jefe_sede: "Jefe de sede",
  jefe_clinica: "Jefe de clínica",
  recepcionista: "Recepcionista",
};

/** Los cargos que registra la gerencia general en Personal (los recepcionistas los registra cada clínica). */
export const CARGOS_DEL_GIMNASIO: readonly Cargo[] = ["gerente_general", "jefe_sede", "jefe_clinica"];

/** Personal de las clínicas afiliadas (mismo grupo que ROLES_CLINICA del back). */
export const ROLES_CLINICA: readonly Rol[] = ["administrador_clinica", "recepcionista_clinica"];
