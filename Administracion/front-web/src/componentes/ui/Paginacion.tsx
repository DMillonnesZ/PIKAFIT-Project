import { IconoChevronDerecha, IconoChevronIzquierda } from "@/componentes/ui/Iconos";
import estilos from "./Paginacion.module.css";

interface Props {
  pagina: number;
  paginas: number;
  onCambiar: (pagina: number) => void;
  /** También con una sola página (el pie de la lista siempre muestra la barra). */
  siempre?: boolean;
}

/** Números a mostrar: siempre la primera y la última, y dos a cada lado de la actual ("…" en los saltos). */
function numeros(pagina: number, paginas: number): (number | "…")[] {
  const visibles = new Set([1, paginas]);
  for (let n = pagina - 2; n <= pagina + 2; n++) if (n >= 1 && n <= paginas) visibles.add(n);
  const ordenados = [...visibles].sort((a, b) => a - b);
  const resultado: (number | "…")[] = [];
  ordenados.forEach((n, i) => {
    if (i > 0 && n - ordenados[i - 1] > 1) resultado.push("…");
    resultado.push(n);
  });
  return resultado;
}

/** Botones de página: ‹ 1 2 3 … 25 ›. */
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
      {numeros(pagina, paginas).map((n, i) =>
        n === "…" ? (
          <span key={`salto-${i}`} className={estilos.salto} aria-hidden="true">
            …
          </span>
        ) : (
          <button
            key={n}
            type="button"
            className={`${estilos.boton} ${n === pagina ? estilos.actual : ""}`}
            aria-current={n === pagina ? "page" : undefined}
            onClick={() => onCambiar(n)}
          >
            {n}
          </button>
        ),
      )}
      <button
        type="button"
        className={estilos.boton}
        disabled={pagina === paginas}
        onClick={() => onCambiar(pagina + 1)}
        aria-label="Página siguiente"
      >
        <IconoChevronDerecha tamano={16} />
      </button>
    </nav>
  );
}
