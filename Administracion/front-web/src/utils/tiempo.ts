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
