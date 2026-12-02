import { useId } from "react";
import { Paginacion } from "./Paginacion";
import estilos from "./PiePaginacion.module.css";

interface Props {
  /** Lo que manda el back con cada página. */
  pagina: number;
  paginas: number;
  porPagina: number;
  /** Opciones de "Mostrar por" (las mismas que acepta el back). */
  tamanos: readonly number[];
  onCambiarPagina: (pagina: number) => void;
  onCambiarPorPagina: (porPagina: number) => void;
}

/** Pie de una lista paginada en el back: páginas al centro y "Mostrar por" a la derecha. */
export function PiePaginacion({
  pagina,
  paginas,
  porPagina,
  tamanos,
  onCambiarPagina,
  onCambiarPorPagina,
}: Props) {
  const id = useId();
  return (
    <footer className={estilos.pie}>
      <div className={estilos.centro}>
        <Paginacion pagina={pagina} paginas={paginas} onCambiar={onCambiarPagina} siempre />
      </div>
      <label className={estilos.tamano} htmlFor={id}>
        Mostrar por:
        <select
          id={id}
          value={porPagina}
          onChange={(evento) => onCambiarPorPagina(Number(evento.target.value))}
        >
          {tamanos.map((tamano) => (
            <option key={tamano} value={tamano}>
              {tamano} por página
            </option>
          ))}
        </select>
      </label>
    </footer>
  );
}
