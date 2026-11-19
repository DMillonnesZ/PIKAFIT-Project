import type { EstadoSocio, FiltrosSocios } from "@/tipos/socios";

/** Texto y color de cada estado (el estado lo calcula el back). */
export const ESTADOS_SOCIO: Record<EstadoSocio, { texto: string; tono: "exito" | "aviso" | "peligro" | "neutro" }> = {
  vigente: { texto: "Activo", tono: "exito" },
  por_vencer: { texto: "Por vencer", tono: "aviso" },
  vencida: { texto: "Vencido", tono: "peligro" },
  por_iniciar: { texto: "Por iniciar", tono: "neutro" },
  inactivo: { texto: "Inactivo", tono: "neutro" },
};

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
