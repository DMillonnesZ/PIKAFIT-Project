/**
 * Iniciales para el avatar: primera letra del primer nombre y del primer apellido.
 * "Ana María Torres Ríos" → "AT" (con nombres y apellidos separados) o, con el nombre completo, la penúltima palabra
 * se toma como primer apellido cuando hay más de dos.
 */
export function iniciales(nombres: string, apellidos?: string): string {
  if (apellidos !== undefined) {
    return `${nombres.trim()[0] ?? ""}${apellidos.trim()[0] ?? ""}`.toUpperCase();
  }
  const partes = nombres.trim().split(/\s+/);
  const apellido = partes.length > 2 ? partes[partes.length - 2] : partes[partes.length - 1];
  return `${partes[0]?.[0] ?? ""}${partes.length > 1 ? (apellido?.[0] ?? "") : ""}`.toUpperCase();
}
