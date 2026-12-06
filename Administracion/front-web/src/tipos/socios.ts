/** Contrato de la API de socios y membresías (back: socios/api/serializers.py). */
import type { PersonaTarjeta } from "./personas";

/** Lo calcula el back con la cuenta y las fechas de la membresía actual. */
export type EstadoSocio = "vigente" | "por_vencer" | "vencida" | "por_iniciar" | "inactivo";

export interface ReferenciaPlan {
  /** null si el plan se eliminó (la membresía conserva su nombre). */
  identificador: string | null;
  nombre: string;
}

export interface MembresiaActual {
  plan: ReferenciaPlan;
  /** "AAAA-MM-DD" */
  fecha_inicio: string;
  fecha_fin: string;
  /** Negativo si ya venció. */
  dias_restantes: number;
}

/** Cuenta del socio en PikaFit (web y app): la activa con el código que le llega al correo y ahí crea su contraseña. */
export type EstadoCuentaApp = "activa" | "pendiente" | "codigo_vencido" | "enviando" | "sin_codigo";

export interface CuentaApp {
  estado: EstadoCuentaApp;
  /** "Cuenta activada", "Pendiente de activar"…: lo arma el back. */
  estado_texto: string;
  /** Hasta cuándo sirve el código (solo si está pendiente). */
  codigo_vence: string | null;
  activada: string | null;
  /** Se le puede enviar un código nuevo desde el panel. */
  reenviable: boolean;
}

export interface Socio {
  identificador: string;
  nombres: string;
  apellidos: string;
  nombre_completo: string;
  dni: string;
  /** Correo con el que activa su cuenta y entra a PikaFit (con su contraseña). */
  correo: string;
  telefono: string;
  sede: { identificador: string; nombre: string } | null;
  membresia: MembresiaActual;
  estado: EstadoSocio;
  /** "Vence en 5 días", "Venció el 10/11/2026"…: lo arma el back. */
  estado_detalle: string;
  activo: boolean;
  fecha_alta: string;
  /** null: aún no registra asistencias. */
  ultima_asistencia: string | null;
  /** "Vino hoy", "Vino hace 5 días", "Aún no registra asistencias": lo arma el back. */
  asistencia_detalle: string;
  /** Lleva más días sin venir que el parámetro "Inactividad del socio" (aparte del estado). */
  sin_asistir: boolean;
  /** null si no se pudo leer. */
  cuenta_app: CuentaApp | null;
}

export interface Membresia {
  plan: string;
  precio: string;
  precio_texto: string;
  duracion_texto: string;
  fecha_inicio: string;
  fecha_fin: string;
  tipo: "alta" | "renovacion";
  tipo_texto: string;
  registrada_por: string;
  fecha_registro: string;
}

/** Detalle (y respuesta de cada cambio): con el historial y desde cuándo empezaría una renovación. */
export interface DetalleSocio extends Socio {
  membresias: Membresia[];
  renovacion_inicio: string;
}

export interface PaginaSocios {
  resultados: Socio[];
  total: number;
  pagina: number;
  paginas: number;
  por_pagina: number;
  /** Rango que se muestra: "Mostrando 1–10 de 248". */
  desde: number;
  hasta: number;
}

/** Filtros de la lista; vacío = sin filtrar. Las fechas van como "AAAA-MM-DD". */
export interface FiltrosSocios {
  busqueda: string;
  /** Estado, plan y sede: varios separados por comas ("vigente,por_vencer"); "" = todos. */
  estado: string;
  plan: string;
  sede: string;
  /** "sin_asistir": los que llevan más días sin venir que el parámetro de inactividad. */
  asistencia: "sin_asistir" | "";
  alta_desde: string;
  alta_hasta: string;
}

export interface DatosPersonalesSocio {
  nombres: string;
  apellidos: string;
  dni: string;
  correo: string;
  telefono: string;
}

export interface PeticionCrearSocio extends DatosPersonalesSocio {
  /** Vacía para un administrador de sede: el back usa la suya. */
  sede: string;
  /** Las fechas no se envían: empieza el día del registro y dura lo que dice el plan. */
  plan: string;
}

/** Del socio solo se cambian el correo y el teléfono: nombres, apellidos, DNI y sede quedan como se registraron. */
export type PeticionEditarSocio = Partial<Pick<DatosPersonalesSocio, "correo" | "telefono">>;

/** Solo el plan: empieza al día siguiente del fin actual o, si ya venció, hoy. */
export interface PeticionRenovar {
  plan: string;
}

/** Tarjeta con total, variación (% frente al mes anterior, null sin datos) y minigráfica. */
export interface NumeroConVariacion {
  total: number;
  variacion: number | null;
  serie: number[];
}

export interface TarjetasSocios {
  socios_totales: NumeroConVariacion;
  /** Con quiénes son (sus círculos van en lugar de la minigráfica). */
  nuevos_mes: NumeroConVariacion & { personas: PersonaTarjeta[] };
  activos: { total: number; porcentaje: number; serie: number[] };
  ingresos_mes: { total: string; total_texto: string; variacion: number | null; serie: number[] };
}
