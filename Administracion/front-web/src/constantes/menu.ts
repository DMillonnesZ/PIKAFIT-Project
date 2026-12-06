import type { ComponentType } from "react";
import {
  IconoCatalogo,
  IconoClinicas,
  IconoComunicados,
  IconoConfiguracion,
  IconoInicio,
  IconoPase,
  IconoPersonal,
  IconoPesa,
  IconoPlanes,
  IconoQr,
  IconoReportes,
  IconoSedes,
  IconoUsuarioReloj,
  IconoUsuarios,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import type { Administrador, Rol } from "@/tipos/autenticacion";
import { esGeneral } from "@/utils/alcance";

export interface OpcionMenu {
  etiqueta: string;
  /** Sin ruta: el módulo aún no existe; se muestra atenuado y sin enlace ("Próximamente"). */
  ruta?: string;
  Icono: ComponentType<PropsIcono>;
  /** Roles que ven la opción. El back igual valida el rol en cada petición. */
  roles: readonly Rol[];
  /** true: solo se marca activa en su ruta exacta (Inicio no se marca dentro de /panel/configuracion). */
  exacta?: boolean;
  /** true: solo la gerencia general (sede principal); un jefe de sede no la ve (HU-006). */
  soloGeneral?: boolean;
}

const GIMNASIO: readonly Rol[] = ["administrador_gimnasio"];
const CLINICA: readonly Rol[] = ["administrador_clinica", "recepcionista_clinica"];
const ADMIN_CLINICA: readonly Rol[] = ["administrador_clinica"];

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
    // Cada zona tiene su inicio: el gimnasio en /panel y la clínica en /clinica
    opciones: [
      { etiqueta: "Inicio", ruta: RUTAS.panel, Icono: IconoInicio, roles: GIMNASIO, exacta: true },
      { etiqueta: "Inicio", ruta: RUTAS.clinica, Icono: IconoInicio, roles: CLINICA, exacta: true },
    ],
  },
  {
    titulo: "Gestión",
    opciones: [
      // El jefe de sede ve y registra solo los socios de su sede
      { etiqueta: "Socios", ruta: RUTAS.socios, Icono: IconoUsuarios, roles: GIMNASIO }, // HU-057, HU-003
      // El jefe de sede consulta el catálogo sin editarlo
      { etiqueta: "Planes", ruta: RUTAS.planes, Icono: IconoPlanes, roles: GIMNASIO }, // HU-057
      // La gerencia general gestiona a la gerencia y a los jefes; un jefe de sede los consulta (HU-005, HU-007)
      { etiqueta: "Personal", ruta: RUTAS.personal, Icono: IconoPersonal, roles: GIMNASIO },
    ],
  },
  {
    titulo: "Instalaciones",
    opciones: [
      // El jefe de sede la ve solo con su sede y sin poder editarla
      { etiqueta: "Sedes", ruta: RUTAS.sedes, Icono: IconoSedes, roles: GIMNASIO }, // HU-010
      // El jefe de sede la consulta sin editar (la guía le sirve para orientar al socio)
      { etiqueta: "Clínicas", ruta: RUTAS.clinicas, Icono: IconoClinicas, roles: GIMNASIO }, // HU-010
      // Cada sede registra y ve solo sus máquinas; la administración general, las de todas
      { etiqueta: "Máquinas", ruta: RUTAS.maquinas, Icono: IconoPesa, roles: GIMNASIO }, // HU-015
    ],
  },
  {
    titulo: "Clínica",
    // El socio pide su atención en la app y la recepción le genera el QR que escanea (HU-011)
    opciones: [
      { etiqueta: "Recepción", ruta: RUTAS.recepcion, Icono: IconoPase, roles: CLINICA },
      // Historial por socio con sus visitas; la recepción solo ve las atenciones de hoy
      { etiqueta: "Socios atendidos", ruta: RUTAS.sociosAtendidos, Icono: IconoUsuarioReloj, roles: ADMIN_CLINICA },
    ],
  },
  {
    titulo: "Mi clínica",
    opciones: [
      { etiqueta: "Recepcionistas", ruta: RUTAS.recepcionistas, Icono: IconoPersonal, roles: ADMIN_CLINICA },
      // Contacto, horario y guía que el socio ve en la app
      { etiqueta: "Configuración", ruta: RUTAS.miClinica, Icono: IconoClinicas, roles: ADMIN_CLINICA },
    ],
  },
  {
    titulo: "Seguimiento",
    opciones: [
      { etiqueta: "Comunicados", ruta: RUTAS.comunicados, Icono: IconoComunicados, roles: GIMNASIO },
      // Escáner QR de la sede e historial: cada sede registra y ve las suyas; la general elige la sede
      { etiqueta: "Asistencias", ruta: RUTAS.asistencias, Icono: IconoQr, roles: GIMNASIO },
      { etiqueta: "Reportes", ruta: RUTAS.reportes, Icono: IconoReportes, roles: GIMNASIO },
      // Rutinas de todas las sedes: cada sede sube y cambia las suyas; la IA las recomienda al socio
      { etiqueta: "Catálogo", ruta: RUTAS.catalogo, Icono: IconoCatalogo, roles: GIMNASIO },
    ],
  },
  {
    titulo: "Sistema",
    opciones: [
      {
        etiqueta: "Configuración",
        ruta: RUTAS.configuracion,
        Icono: IconoConfiguracion,
        roles: GIMNASIO,
        soloGeneral: true,
      }, // HU-060
    ],
  },
];

/** Grupos con solo las opciones de la cuenta (rol y alcance); un grupo sin opciones no se muestra. */
export function menuPara(administrador: Administrador): GrupoMenu[] {
  const general = esGeneral(administrador);
  return GRUPOS_MENU.map((grupo) => ({
    ...grupo,
    opciones: grupo.opciones.filter(
      (opcion) => opcion.roles.includes(administrador.rol) && (!opcion.soloGeneral || general),
    ),
  })).filter((grupo) => grupo.opciones.length > 0);
}
