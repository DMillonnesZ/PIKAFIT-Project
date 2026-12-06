/**
 * Valor de un filtro de varias opciones ("a,b") para lo que acepta una sola (las tarjetas de resumen por sede): la
 * elegida si es una; con varias o ninguna, "" (todas).
 */
export function unaSola(valor: string): string {
  return valor.includes(",") ? "" : valor;
}
