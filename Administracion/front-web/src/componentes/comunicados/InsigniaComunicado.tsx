import type { EstadoComunicado } from "@/tipos/comunicados";
import estilos from "./InsigniaComunicado.module.css";

/** Píldora del estado: verde publicado, ámbar programado, gris borrador, finalizado y archivado. Texto del back. */
export function InsigniaComunicado({ estado, texto }: { estado: EstadoComunicado; texto: string }) {
  return (
    <span className={`${estilos.insignia} ${estilos[estado]}`}>
      <span className={estilos.punto} aria-hidden="true" />
      {texto}
    </span>
  );
}
