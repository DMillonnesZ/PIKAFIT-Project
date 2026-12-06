import { IconoComunicados } from "@/componentes/ui/Iconos";
import type { Comunicado } from "@/tipos/panel";
import { formatearHace } from "@/utils/tiempo";
import { EstadoVacio } from "./EstadoVacio";
import estilos from "./ListasInicio.module.css";

/** Últimos comunicados enviados a los socios. */
export function ListaComunicados({ comunicados, vacio }: { comunicados: readonly Comunicado[] | null; vacio: string }) {
  if (!comunicados || comunicados.length === 0) return <EstadoVacio Icono={IconoComunicados} texto={vacio} />;

  return (
    <ul className={estilos.lista}>
      {comunicados.map((comunicado, i) => (
        <li key={`${comunicado.fecha}-${i}`} className={estilos.fila}>
          <span className={estilos.icono}>
            <IconoComunicados tamano={22} />
          </span>
          <span className={estilos.texto}>
            <strong className={estilos.titulo}>{comunicado.titulo}</strong>
            <span className={estilos.detalle}>{comunicado.resumen}</span>
          </span>
          <time className={estilos.fecha} dateTime={comunicado.fecha}>
            {formatearHace(comunicado.fecha)}
          </time>
        </li>
      ))}
    </ul>
  );
}
