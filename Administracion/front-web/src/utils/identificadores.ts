/** "ana-torres-1a2b3c4d5e6f7g8" → "1a2b3c4d5e6f7g8": el código fijo de un identificador público (el slug puede cambiar). */
export function codigoDe(identificador: string): string {
  return identificador.slice(identificador.lastIndexOf("-") + 1);
}

/** Texto para buscar sin importar mayúsculas ni tildes: "Martínez" → "martinez". */
export function normalizarBusqueda(texto: string): string {
  return texto
    .normalize("NFD")
    .replace(/[̀-ͯ]/g, "")
    .toLowerCase()
    .trim();
}
