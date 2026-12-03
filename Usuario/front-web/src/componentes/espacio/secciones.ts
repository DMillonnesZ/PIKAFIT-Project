import type { JSX } from "react";
import {
  IconoCampana,
  IconoCoach,
  IconoPesa,
  IconoQr,
  IconoSalud,
  IconoUsuario,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";

export interface Seccion {
  ruta: string;
  nombre: string;
  Icono: (props: PropsIcono) => JSX.Element;
  /** Lleva el número de comunicados no leídos. */
  conNoLeidos?: boolean;
}

/** Secciones del espacio del socio, de izquierda a derecha: abajo en el celular y arriba en la computadora. */
export const SECCIONES: readonly Seccion[] = [
  { ruta: RUTAS.coach, nombre: "Coach IA", Icono: IconoCoach },
  { ruta: RUTAS.rutina, nombre: "Rutina", Icono: IconoPesa },
  { ruta: RUTAS.resultados, nombre: "Resultados", Icono: IconoSalud },
  { ruta: RUTAS.qr, nombre: "QR", Icono: IconoQr },
  { ruta: RUTAS.comunicados, nombre: "Comunicados", Icono: IconoCampana, conNoLeidos: true },
  { ruta: RUTAS.perfil, nombre: "Perfil", Icono: IconoUsuario },
];

/** Posición de la sección de esa URL; sin ninguna (no debería pasar en el espacio), Rutina. */
export function seccionActual(pathname: string): number {
  const encontrada = SECCIONES.findIndex(({ ruta }) => pathname.startsWith(ruta));
  return encontrada === -1 ? 1 : encontrada;
}
