import type { EstadoCuentaApp, EstadoSocio, FiltrosSocios } from "@/tipos/socios";

/** Texto y color de cada estado (el estado lo calcula el back). */
export const ESTADOS_SOCIO: Record<EstadoSocio, { texto: string; tono: "exito" | "aviso" | "peligro" | "neutro" }> = {
  vigente: { texto: "Activo", tono: "exito" },
  por_vencer: { texto: "Por vencer", tono: "aviso" },
  vencida: { texto: "Vencido", tono: "peligro" },
  por_iniciar: { texto: "Por iniciar", tono: "neutro" },
  inactivo: { texto: "Inactivo", tono: "neutro" },
};

/** Tono de la píldora de la cuenta del socio (el texto lo manda el back). */
export const TONOS_CUENTA_APP: Record<EstadoCuentaApp, "exito" | "aviso" | "peligro" | "neutro"> = {
  activa: "exito",
  pendiente: "aviso",
  codigo_vencido: "peligro",
  enviando: "neutro",
  sin_codigo: "neutro",
};

/**
 * Cada cuánto se vuelve a pedir la lista o el detalle, sin recargar, mientras la pestaña está a la vista:
 * rápido si un código se está enviando (sale en segundos) y más espaciado si hay socios que aún no activan su cuenta
 * (la activan desde la web o la app en cualquier momento).
 */
export const REFRESCO_ENVIANDO_MS = 3000;
export const REFRESCO_PENDIENTE_MS = 10000;

/** Cada cuánto refrescar según cómo están las cuentas que se ven (null: solo al volver a la pestaña). */
export function intervaloRefresco(estados: readonly (EstadoCuentaApp | undefined)[]): number | null {
  if (estados.includes("enviando")) return REFRESCO_ENVIANDO_MS;
  if (estados.some((estado) => estado === "pendiente" || estado === "codigo_vencido" || estado === "sin_codigo")) {
    return REFRESCO_PENDIENTE_MS;
  }
  return null;
}

export const OPCIONES_ESTADO = (Object.keys(ESTADOS_SOCIO) as EstadoSocio[]).map((estado) => ({
  valor: estado,
  texto: ESTADOS_SOCIO[estado].texto,
}));

/** Filtro de asistencia (el número de días lo define el parámetro "Inactividad del socio"). */
export const OPCIONES_ASISTENCIA = [{ valor: "sin_asistir", texto: "Sin asistir" }] as const;

export const FILTROS_VACIOS: FiltrosSocios = {
  busqueda: "",
  estado: "",
  plan: "",
  sede: "",
  asistencia: "",
  alta_desde: "",
  alta_hasta: "",
};

/** "Mostrar por" de la tabla (los mismos que acepta el back). */
export const TAMANOS_PAGINA = [10, 20, 50] as const;
