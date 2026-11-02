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
