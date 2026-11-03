import type { ComponentType } from "react";
import {
  IconoClinicas,
  IconoComunicados,
  IconoConfiguracion,
  IconoInicio,
  IconoPase,
  IconoPersonal,
  IconoPesa,
  IconoPlanes,
  IconoReportes,
  IconoSedes,
  IconoUsuarios,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import type { Rol } from "@/tipos/autenticacion";
import { TODOS_LOS_ROLES } from "./roles";

export interface OpcionMenu {
  etiqueta: string;
  /** Sin ruta: el módulo aún no existe; se muestra atenuado y sin enlace ("Próximamente"). */
  ruta?: string;
  Icono: ComponentType<PropsIcono>;
  /** Roles que ven la opción. El back igual valida el rol en cada petición. */
  roles: readonly Rol[];
  /** true: solo se marca activa en su ruta exacta (Inicio no se marca dentro de /panel/configuracion). */
  exacta?: boolean;
}

const GIMNASIO: readonly Rol[] = ["administrador_gimnasio"];
const CLINICA: readonly Rol[] = ["administrador_clinica", "recepcionista_clinica"];

export interface GrupoMenu {
  /** null: grupo sin título (Inicio). */
  titulo: string | null;
  opciones: readonly OpcionMenu[];
}

/**
 * Menú lateral agrupado por tema (CA-001.1: cada rol ve solo sus opciones).
 * Las opciones sin ruta aún no existen: cuando su HU esté lista se les agrega la ruta.
 */
export const GRUPOS_MENU: readonly GrupoMenu[] = [
  {
    titulo: null,
    opciones: [{ etiqueta: "Inicio", ruta: RUTAS.panel, Icono: IconoInicio, roles: TODOS_LOS_ROLES, exacta: true }],
  },
  {
    titulo: "Gestión",
    opciones: [
      { etiqueta: "Socios", Icono: IconoUsuarios, roles: GIMNASIO }, // HU-057, HU-003
      { etiqueta: "Planes", Icono: IconoPlanes, roles: GIMNASIO }, // HU-057
      { etiqueta: "Personal", ruta: RUTAS.personal, Icono: IconoPersonal, roles: GIMNASIO }, // HU-005, HU-007
    ],
  },
  {
    titulo: "Instalaciones",
    opciones: [
      { etiqueta: "Sedes", Icono: IconoSedes, roles: GIMNASIO }, // HU-010
      { etiqueta: "Clínicas", Icono: IconoClinicas, roles: GIMNASIO }, // HU-010
      { etiqueta: "Máquinas", Icono: IconoPesa, roles: GIMNASIO }, // HU-015
    ],
  },
  {
    titulo: "Clínica",
    opciones: [{ etiqueta: "Pases médicos", Icono: IconoPase, roles: CLINICA }], // HU-011
  },
  {
    titulo: "Seguimiento",
    opciones: [
      { etiqueta: "Comunicados", Icono: IconoComunicados, roles: GIMNASIO },
      { etiqueta: "Reportes", Icono: IconoReportes, roles: GIMNASIO },
    ],
  },
  {
    titulo: "Sistema",
    opciones: [{ etiqueta: "Configuración", ruta: RUTAS.configuracion, Icono: IconoConfiguracion, roles: GIMNASIO }], // HU-060
  },
];

/** Grupos con solo las opciones del rol; un grupo sin opciones para ese rol no se muestra. */
export function menuParaRol(rol: Rol): GrupoMenu[] {
  return GRUPOS_MENU.map((grupo) => ({
    ...grupo,
    opciones: grupo.opciones.filter((opcion) => opcion.roles.includes(rol)),
  })).filter((grupo) => grupo.opciones.length > 0);
}
