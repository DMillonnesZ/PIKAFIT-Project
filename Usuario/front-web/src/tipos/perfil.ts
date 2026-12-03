/** Contrato del perfil del socio (back de Usuario: PerfilResponse). Lo que falta no viene. */

import type { Objetivo } from "./ia";

export interface Perfil {
  identificador: string;
  nombres: string;
  apellidos: string;
  correo: string;
  dni?: string;
  telefono?: string;
  sede?: { identificador: string; nombre: string };
  /** Fechas en formato "2026-12-31"; vigente: hoy está dentro de su membresía. */
  membresia?: { plan?: string; fecha_inicio?: string; fecha_fin?: string; vigente: boolean };
  fecha_nacimiento?: string;
  edad?: number;
  peso_kg?: number;
  altura_cm?: number;
  /** Índice de masa corporal (lo calcula el back). */
  imc?: number;
  objetivo?: Objetivo;
  alergias?: string;
  /** La foto como data URL. */
  foto_url?: string;
}

/** Lo que el socio puede cambiar: se envía el formulario completo (null quita el dato). */
export interface CambiosPerfil {
  telefono: string;
  fecha_nacimiento: string | null;
  peso_kg: number | null;
  altura_cm: number | null;
  objetivo: Objetivo | null;
  alergias: string | null;
}

export interface PeticionCambioContrasena {
  actual: string;
  nueva: string;
}
