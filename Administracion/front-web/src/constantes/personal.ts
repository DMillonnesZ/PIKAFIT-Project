import type { ComponentType } from "react";
import {
  IconoClinicas,
  IconoEscudo,
  IconoMaletin,
  IconoSedes,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import type { Cargo, EstadoPersonal } from "@/tipos/personal";

export interface GrupoPersonal {
  cargo: Cargo;
  titulo: string;
  /** Nombre corto para las tarjetas de arriba. */
  corto: string;
  Icono: ComponentType<PropsIcono>;
  vacio: string;
}

const GERENCIA: GrupoPersonal = {
  cargo: "gerente_general",
  titulo: "Gerencia general",
  corto: "Gerencia",
  Icono: IconoEscudo,
  vacio: "Aún no hay cuentas de la gerencia general.",
};
const JEFES_SEDE: GrupoPersonal = {
  cargo: "jefe_sede",
  titulo: "Jefes de sede",
  corto: "Jefes de sede",
  Icono: IconoSedes,
  vacio: "Aún no hay jefes de sede.",
};
const JEFES_CLINICA: GrupoPersonal = {
  cargo: "jefe_clinica",
  titulo: "Jefes de clínica",
  corto: "Jefes de clínica",
  Icono: IconoClinicas,
  vacio: "Aún no hay jefes de clínica.",
};

/** Personal que gestiona la gerencia general, un grupo por cargo en el orden de la pantalla. */
export const GRUPOS_PERSONAL: readonly GrupoPersonal[] = [GERENCIA, JEFES_SEDE, JEFES_CLINICA];

/** Lo que consulta un jefe de sede: los demás jefes (sin la gerencia). */
export const GRUPOS_JEFES: readonly GrupoPersonal[] = [JEFES_SEDE, JEFES_CLINICA];

/** Pantalla de Recepcionistas del jefe de la clínica: un solo grupo. */
export const GRUPOS_RECEPCION: readonly GrupoPersonal[] = [
  {
    cargo: "recepcionista",
    titulo: "Recepcionistas de tu clínica",
    corto: "Recepcionistas",
    Icono: IconoMaletin,
    vacio: "Aún no hay recepcionistas. Agrégalos para que generen el QR de atención.",
  },
];

/** Qué hace cada cargo que registra la gerencia general (se muestra al elegirlo). */
export const DESCRIPCION_CARGO: Partial<Record<Cargo, string>> = {
  gerente_general: "Uno solo. Su sede es la principal; ve y gestiona todas.",
  jefe_sede: "Gestiona solo la sede que le asignes, también la principal.",
  jefe_clinica: "Administra su clínica y registra a sus recepcionistas.",
};

export const TEXTO_ESTADO: Record<EstadoPersonal, string> = {
  activo: "Activo",
  inactivo: "Inactivo",
  pendiente: "Pendiente de activación",
};
