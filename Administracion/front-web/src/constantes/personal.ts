import type { ComponentType } from "react";
import { IconoClinicas, IconoEscudo, IconoMaletin, type PropsIcono } from "@/componentes/ui/Iconos";
import type { Rol } from "@/tipos/autenticacion";
import type { EstadoPersonal } from "@/tipos/personal";

/**
 * Las clínicas llegan con la HU-010. Mientras no existan, los roles de clínica no se pueden asignar
 * (el back responde que no hay clínicas registradas). Al terminar esa HU se cambia a true y se agrega el selector.
 */
export const CLINICAS_DISPONIBLES = false;

export interface GrupoPersonal {
  rol: Rol;
  titulo: string;
  /** Nombre corto para las tarjetas de arriba. */
  corto: string;
  Icono: ComponentType<PropsIcono>;
  vacio: string;
}

/** Un grupo por rol, en el orden de la pantalla. */
export const GRUPOS_PERSONAL: readonly GrupoPersonal[] = [
  {
    rol: "administrador_gimnasio",
    titulo: "Administradores del gimnasio",
    corto: "Administradores",
    Icono: IconoEscudo,
    vacio: "Aún no hay administradores del gimnasio.",
  },
  {
    rol: "recepcionista_clinica",
    titulo: "Recepcionistas de clínica",
    corto: "Recepcionistas",
    Icono: IconoMaletin,
    vacio: "Aún no hay recepcionistas. Podrás registrarlos cuando se active Clínicas.",
  },
  {
    rol: "administrador_clinica",
    titulo: "Administradores de clínica",
    corto: "Admin. de clínica",
    Icono: IconoClinicas,
    vacio: "Aún no hay administradores de clínica. Podrás registrarlos cuando se active Clínicas.",
  },
];

export const TEXTO_ESTADO: Record<EstadoPersonal, string> = {
  activo: "Activo",
  inactivo: "Inactivo",
  pendiente: "Pendiente de activación",
};
