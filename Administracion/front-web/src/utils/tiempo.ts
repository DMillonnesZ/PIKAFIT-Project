/** 59 → "0:59" · 75 → "1:15" */
export function formatearCuenta(segundos: number): string {
  const minutos = Math.floor(segundos / 60);
  const resto = segundos % 60;
  return `${minutos}:${String(resto).padStart(2, "0")}`;
}

/** 45 → "45 segundos" · 600 → "10 minutos" */
export function formatearEspera(segundos: number): string {
  if (segundos < 60) return segundos === 1 ? "1 segundo" : `${segundos} segundos`;
  const minutos = Math.ceil(segundos / 60);
  return minutos === 1 ? "1 minuto" : `${minutos} minutos`;
}

/** "2026-11-21T20:05:00Z" → "21 nov 2026" (hora de Lima) */
export function formatearFecha(iso: string): string {
  return new Date(iso)
    .toLocaleDateString("es-PE", { day: "numeric", month: "short", year: "numeric", timeZone: "America/Lima" })
    .replace(".", "");
}

const RELATIVO = new Intl.RelativeTimeFormat("es", { numeric: "auto" });

/** Hace cuánto pasó: "Hace 5 minutos", "Hace 2 horas", "Ayer"; desde 7 días, la fecha. */
export function formatearHace(iso: string, ahora: Date = new Date()): string {
  const texto = haceCuanto(iso, ahora);
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}

function haceCuanto(iso: string, ahora: Date): string {
  const segundos = Math.round((new Date(iso).getTime() - ahora.getTime()) / 1000);
  const minutos = Math.round(segundos / 60);
  const horas = Math.round(segundos / 3600);
  const dias = Math.round(segundos / 86400);
  if (Math.abs(segundos) < 60) return "hace un momento";
  if (Math.abs(minutos) < 60) return RELATIVO.format(minutos, "minute");
  if (Math.abs(horas) < 24) return RELATIVO.format(horas, "hour");
  if (Math.abs(dias) < 7) return RELATIVO.format(dias, "day");
  return formatearFecha(iso);
}

const ZONA_LIMA = "America/Lima";

/** "2026-11-23" → "23/11/2026" (fecha sin hora: se lee tal cual, sin zona horaria). */
export function formatearDia(fecha: string): string {
  const [anio, mes, dia] = fecha.split("-");
  return `${dia}/${mes}/${anio}`;
}

/** "2026-11-21T20:05:00Z" → "21/11/2026" (hora de Lima). */
export function formatearDiaDe(iso: string): string {
  return new Date(iso).toLocaleDateString("es-PE", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    timeZone: ZONA_LIMA,
  });
}

/** Hoy en Lima como "AAAA-MM-DD" (valor inicial de un campo de fecha). */
export function hoyEnLima(): string {
  return new Date().toLocaleDateString("en-CA", { timeZone: ZONA_LIMA });
}

/** "2026-11-23T15:24:00Z" → "Hoy 10:24", "Ayer 18:40" o "21/11/2026" (hora de Lima). */
export function formatearMomento(iso: string): string {
  const fecha = new Date(iso);
  const dia = (momento: Date) => momento.toLocaleDateString("en-CA", { timeZone: ZONA_LIMA });
  const hora = fecha.toLocaleTimeString("es-PE", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
    timeZone: ZONA_LIMA,
  });
  const hoy = new Date();
  const ayer = new Date(hoy.getTime() - 86_400_000);
  if (dia(fecha) === dia(hoy)) return `Hoy ${hora}`;
  if (dia(fecha) === dia(ayer)) return `Ayer ${hora}`;
  return formatearDiaDe(iso);
}

/** "2025-01-10T…" → "10 ene. 2025" (hora de Lima). */
export function formatearFechaCorta(iso: string): string {
  return new Date(iso).toLocaleDateString("es-PE", {
    day: "numeric",
    month: "short",
    year: "numeric",
    timeZone: ZONA_LIMA,
  });
}

/** "25 nov 2026, 09:00" (hora de Lima). */
export function formatearFechaHora(iso: string): string {
  const fecha = new Date(iso);
  const dia = fecha
    .toLocaleDateString("es-PE", { day: "numeric", month: "short", year: "numeric", timeZone: "America/Lima" })
    .replace(".", "");
  const hora = fecha.toLocaleTimeString("es-PE", { hour: "2-digit", minute: "2-digit", hour12: false, timeZone: "America/Lima" });
  return `${dia}, ${hora}`;
}

/** ISO del back → "2026-11-25T09:00" para un input datetime-local (hora del equipo). */
export function aFechaHoraLocal(iso: string | null): string {
  if (!iso) return "";
  const fecha = new Date(iso);
  const dos = (numero: number) => String(numero).padStart(2, "0");
  return `${fecha.getFullYear()}-${dos(fecha.getMonth() + 1)}-${dos(fecha.getDate())}T${dos(fecha.getHours())}:${dos(fecha.getMinutes())}`;
}

/** "2026-11-25T09:00" del input → ISO en UTC para el back (vacío: null). */
export function desdeFechaHoraLocal(valor: string): string | null {
  return valor ? new Date(valor).toISOString() : null;
}

/** "2026-11-26T21:42:00Z" → "16:42" (hora de Lima, 24 horas). */
export function horaDe(iso: string): string {
  return new Date(iso).toLocaleTimeString("es-PE", {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
    timeZone: ZONA_LIMA,
  });
}

/** "2026-11-26" + 3 días → "2026-11-29" (fechas sin hora, sin zona). */
export function sumarDias(fecha: string, dias: number): string {
  const [anio, mes, dia] = fecha.split("-").map(Number);
  return new Date(Date.UTC(anio, mes - 1, dia + dias)).toISOString().slice(0, 10);
}

/**
 * Último día de una membresía según la duración del plan, con la misma regla del back (socios/dominio/fechas.py):
 * 23/11 con 1 mes → 22/12 (si el día no existe en el mes destino, el último del mes); con 1 día → 23/11.
 */
export function finDeMembresia(inicio: string, duracion: number, unidad: "dias" | "meses"): string {
  if (unidad === "dias") return sumarDias(inicio, duracion - 1);
  const [anio, mes, dia] = inicio.split("-").map(Number);
  const indice = mes - 1 + duracion;
  const anioFin = anio + Math.floor(indice / 12);
  const mesFin = indice % 12;
  const ultimoDia = new Date(Date.UTC(anioFin, mesFin + 1, 0)).getUTCDate();
  const mismoDia = new Date(Date.UTC(anioFin, mesFin, Math.min(dia, ultimoDia))).toISOString().slice(0, 10);
  return sumarDias(mismoDia, -1);
}
