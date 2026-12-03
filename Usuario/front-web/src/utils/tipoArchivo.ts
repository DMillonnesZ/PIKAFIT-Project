import type { TipoArchivo } from "@/componentes/ui/LogoArchivo";

/** Tipo de archivo por su nombre ("examen.pdf" → pdf); sin extensión conocida, PDF. */
export function tipoDeArchivo(nombre: string): TipoArchivo {
  const extension = nombre.toLowerCase().split(".").pop() ?? "";
  if (["doc", "docx"].includes(extension)) return "word";
  if (["xls", "xlsx", "csv"].includes(extension)) return "excel";
  if (["jpg", "jpeg", "png", "webp", "heic"].includes(extension)) return "imagen";
  return "pdf";
}
