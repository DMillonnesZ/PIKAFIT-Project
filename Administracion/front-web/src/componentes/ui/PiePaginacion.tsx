import { useId } from "react";
import { Paginacion } from "./Paginacion";
import estilos from "./PiePaginacion.module.css";

interface Props {
  /** Lo que manda el back con cada página. */
  pagina: number;
  paginas: number;
  total: number;
  desde: number;
  hasta: number;
  porPagina: number;
  /** Opciones de "Mostrar por" (las mismas que acepta el back). */
  tamanos: readonly number[];
  /** "socio" / "socios" */
  singular: string;
  plural: string;
  onCambiarPagina: (pagina: number) => void;
  onCambiarPorPagina: (porPagina: number) => void;
}

/** Pie de una lista paginada en el back: "Mostrando 1–10 de 248 socios", páginas y "Mostrar por". */
export function PiePaginacion({
  pagina,
  paginas,
  total,
  desde,
  hasta,
  porPagina,
  tamanos,
  singular,
  plural,
  onCambiarPagina,
  onCambiarPorPagina,
}: Props) {
  const id = useId();
  return (
    <footer className={estilos.pie}>
      <p className={estilos.rango}>
        {total ? `Mostrando ${desde}–${hasta} de ${total} ${total === 1 ? singular : plural}` : `Sin ${plural}`}
      </p>
      <div className={estilos.centro}>
        <Paginacion pagina={pagina} paginas={paginas} onCambiar={onCambiarPagina} siempre />
      </div>
      <label className={estilos.tamano} htmlFor={id}>
        Mostrar por:
        <select id={id} value={porPagina} onChange={(evento) => onCambiarPorPagina(Number(evento.target.value))}>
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
