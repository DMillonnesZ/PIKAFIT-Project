import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import type { TablaReporte as Datos } from "@/tipos/reportes";
import estilos from "./TablaReporte.module.css";

interface Props {
  tabla: Datos;
  vacio?: string;
  /** Con paginación: la tabla trae pagina, paginas, desde y hasta. */
  porPagina?: number;
  tamanos?: readonly number[];
  onCambiarPagina?: (pagina: number) => void;
  onCambiarPorPagina?: (porPagina: number) => void;
}

const A_LA_DERECHA = new Set(["numero", "soles", "porcentaje"]);

/** Tabla de un reporte con los textos que ya formateó el back; los números van alineados a la derecha. */
export function TablaReporte({
  tabla,
  vacio = "Sin datos en este rango.",
  porPagina,
  tamanos,
  onCambiarPagina,
  onCambiarPorPagina,
}: Props) {
  return (
    <div className={estilos.contenedor}>
      {tabla.filas.length === 0 ? (
        <p className={estilos.vacio}>{vacio}</p>
      ) : (
        <div className={estilos.desplazable}>
          <table className={estilos.tabla}>
            <thead>
              <tr>
                {tabla.columnas.map((columna) => (
                  <th key={columna.titulo} className={A_LA_DERECHA.has(columna.tipo) ? estilos.derecha : ""}>
                    {columna.titulo}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {tabla.filas.map((fila, i) => (
                <tr key={i}>
                  {fila.map((celda, j) => (
                    <td key={j} className={A_LA_DERECHA.has(tabla.columnas[j]?.tipo) ? estilos.derecha : ""}>
                      {celda}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {porPagina && tamanos && onCambiarPagina && onCambiarPorPagina && tabla.pagina !== undefined && (
        <PiePaginacion
          pagina={tabla.pagina}
          paginas={tabla.paginas ?? 1}
          total={tabla.total}
          desde={tabla.desde ?? 0}
          hasta={tabla.hasta ?? 0}
          porPagina={porPagina}
          tamanos={tamanos}
          singular="registro"
          plural="registros"
          onCambiarPagina={onCambiarPagina}
          onCambiarPorPagina={onCambiarPorPagina}
        />
      )}
    </div>
  );
}
