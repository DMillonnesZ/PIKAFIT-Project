/** Primera palabra de un texto (Ana María → Ana). */
export function primeraPalabra(texto: string): string {
  return texto.trim().split(/\s+/)[0] ?? "";
}
