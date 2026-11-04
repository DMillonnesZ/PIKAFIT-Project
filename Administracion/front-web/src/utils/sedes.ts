import type { Sede } from "@/tipos/sedes";

/** "987654321" → "987 654 321"; "014567890" → "01 456 7890". Solo para mostrar: se guarda sin espacios. */
export function formatearTelefono(telefono: string): string {
  const prefijo = telefono.startsWith("+51") ? "+51 " : "";
  const numero = telefono.replace(/^\+51/, "");
  if (/^9\d{8}$/.test(numero)) return `${prefijo}${numero.replace(/(\d{3})(\d{3})(\d{3})/, "$1 $2 $3")}`;
  if (/^01\d{7}$/.test(numero)) return `${prefijo}${numero.replace(/(\d{2})(\d{3})(\d{4})/, "$1 $2 $3")}`;
  return `${prefijo}${numero}`;
}

/** "06:00 – 22:00" */
export function horarioDe(sede: Pick<Sede, "hora_apertura" | "hora_cierre">): string {
  return `${sede.hora_apertura} – ${sede.hora_cierre}`;
}

/** "Miraflores, Lima" (sin repetir cuando el distrito se llama como el departamento). */
export function zonaDe(sede: Pick<Sede, "distrito" | "provincia" | "departamento">): string {
  const partes = [sede.distrito, sede.provincia, sede.departamento].filter(
    (parte, i, todas) => parte && todas.indexOf(parte) === i,
  );
  return partes.join(", ");
}
