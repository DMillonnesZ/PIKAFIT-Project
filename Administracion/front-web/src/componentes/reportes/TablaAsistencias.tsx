import { Link } from "react-router-dom";
import { IconoOjo } from "@/componentes/ui/Iconos";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { RUTAS } from "@/rutas/rutas";
import type { DetalleAsistencias } from "@/tipos/reportes";
import estilos from "./TablaReporte.module.css";
import propios from "./TablaAsistencias.module.css";

interface Props {
  detalle: DetalleAsistencias;
  porPagina: number;
  tamanos: readonly number[];
  onCambiarPagina: (pagina: number) => void;
  onCambiarPorPagina: (porPagina: number) => void;
}

/** Detalle por socio del reporte de asistencias: cuántas veces vino, la última y su tasa; el ojo abre su ficha. */
export function TablaAsistencias({ detalle, porPagina, tamanos, onCambiarPagina, onCambiarPorPagina }: Props) {
  return (
    <div className={estilos.contenedor}>
      {detalle.filas.length === 0 ? (
        <p className={estilos.vacio}>Ningún socio asistió en este rango.</p>
      ) : (
        <div className={estilos.desplazable}>
          <table className={estilos.tabla}>
            <thead>
              <tr>
                <th>Socio</th>
                <th>Plan</th>
                <th>Sede</th>
                <th className={estilos.derecha}>Asistencias</th>
                <th>Última asistencia</th>
                <th>Tasa de asistencia</th>
                <th aria-label="Ver socio" />
              </tr>
            </thead>
            <tbody>
              {detalle.filas.map((fila) => (
                <tr key={fila.identificador}>
                  <td>
                    <span className={propios.nombre}>{fila.socio}</span>
                    <span className={propios.dni}>DNI {fila.dni}</span>
                  </td>
                  <td>{fila.plan || "—"}</td>
                  <td>{fila.sede}</td>
                  <td className={estilos.derecha}>{fila.asistencias}</td>
                  <td className={propios.fecha}>{fila.ultima}</td>
                  <td>
                    <span className={propios.tasa}>
                      <span className={propios.barra} aria-hidden="true">
                        <span style={{ width: `${fila.tasa}%` }} />
                      </span>
                      <span className={propios.porcentaje}>{fila.tasa}%</span>
                    </span>
                  </td>
                  <td className={propios.accion}>
                    <Link
                      to={`${RUTAS.socios}?socio=${encodeURIComponent(fila.identificador)}`}
                      className={propios.ver}
                      aria-label={`Ver a ${fila.socio}`}
                      title="Ver socio"
                    >
                      <IconoOjo tamano={18} />
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <PiePaginacion
        pagina={detalle.pagina}
        paginas={detalle.paginas}
        total={detalle.total}
        desde={detalle.desde}
        hasta={detalle.hasta}
        porPagina={porPagina}
        tamanos={tamanos}
        singular="socio"
        plural="socios"
        onCambiarPagina={onCambiarPagina}
        onCambiarPorPagina={onCambiarPorPagina}
      />
    </div>
  );
}
