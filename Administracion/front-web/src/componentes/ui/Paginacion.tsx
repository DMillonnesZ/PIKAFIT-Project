import { IconoChevronDerecha, IconoChevronIzquierda } from "@/componentes/ui/Iconos";
import estilos from "./Paginacion.module.css";

interface Props {
  pagina: number;
  paginas: number;
  onCambiar: (pagina: number) => void;
  /** También con una sola página (el pie de la lista siempre muestra la barra). */
  siempre?: boolean;
}

const VISIBLES = 4;

/** Ventana de hasta 4 páginas seguidas con la actual dentro: con las flechas avanza de una en una. */
function numeros(pagina: number, paginas: number): number[] {
  const inicio = Math.min(Math.max(pagina - 1, 1), Math.max(paginas - VISIBLES + 1, 1));
  return Array.from({ length: Math.min(VISIBLES, paginas) }, (_, i) => inicio + i);
}

/** Botones de página: ‹ 1 2 3 4 ›. */
export function Paginacion({ pagina, paginas, onCambiar, siempre = false }: Props) {
  if (paginas <= 1 && !siempre) return null;
  return (
    <nav className={estilos.paginacion} aria-label="Páginas">
      <button
        type="button"
        className={estilos.boton}
        disabled={pagina === 1}
        onClick={() => onCambiar(pagina - 1)}
        aria-label="Página anterior"
      >
        <IconoChevronIzquierda tamano={16} />
      </button>
      {numeros(pagina, Math.max(paginas, 1)).map((n) => (
        <button
          key={n}
          type="button"
          className={`${estilos.boton} ${n === pagina ? estilos.actual : ""}`}
          aria-current={n === pagina ? "page" : undefined}
          onClick={() => onCambiar(n)}
        >
          {n}
        </button>
      ))}
      <button
        type="button"
        className={estilos.boton}
        disabled={pagina >= paginas}
        onClick={() => onCambiar(pagina + 1)}
        aria-label="Página siguiente"
      >
        <IconoChevronDerecha tamano={16} />
      </button>
    </nav>
  );
}
