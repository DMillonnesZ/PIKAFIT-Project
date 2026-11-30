/** 45 → "45 segundos" · 90 → "2 minutos" */
export function formatearEspera(segundos: number): string {
  if (segundos < 60) return segundos === 1 ? "1 segundo" : `${segundos} segundos`;
  const minutos = Math.ceil(segundos / 60);
  return minutos === 1 ? "1 minuto" : `${minutos} minutos`;
}

const FECHA = new Intl.DateTimeFormat("es-PE", { day: "numeric", month: "short", year: "numeric" });

/** "2026-11-30T14:05:00Z" → "30 nov 2026" (hora de Perú). */
export function formatearFecha(iso: string): string {
  const fecha = new Date(iso);
  return Number.isNaN(fecha.getTime()) ? "" : FECHA.format(fecha);
}
