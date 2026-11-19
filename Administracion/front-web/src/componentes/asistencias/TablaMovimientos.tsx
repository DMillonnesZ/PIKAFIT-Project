import { Link } from "react-router-dom";
import { IconoOjo } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import type { Movimiento } from "@/tipos/asistencias";
import { formatearDiaDe, horaDe } from "@/utils/tiempo";
import estilos from "./TablaMovimientos.module.css";

interface Props {
  filas: readonly Movimiento[];
  /** Historial: agrega DNI, quién registró, el método y el enlace al socio. */
  completa?: boolean;
  vacio: string;
  cargando?: boolean;
}

const METODOS = { qr: "QR", manual: "DNI" } as const;

/** Ingresos y salidas: fecha, hora, socio, tipo y sede (en el historial, también quién y cómo se registró). */
export function TablaMovimientos({ filas, completa = false, vacio, cargando = false }: Props) {
  if (filas.length === 0) return <p className={estilos.vacio}>{cargando ? "Cargando…" : vacio}</p>;

  return (
    <div className={`${estilos.desplazable} ${cargando ? estilos.cargando : ""}`}>
      <table className={estilos.tabla}>
        <thead>
          <tr>
            <th scope="col">Fecha</th>
            <th scope="col">Hora</th>
            <th scope="col">Socio</th>
            <th scope="col">Tipo</th>
            <th scope="col">Sede</th>
            {completa && (
              <>
                <th scope="col">Registró</th>
                <th scope="col">Método</th>
                <th scope="col" aria-label="Ver socio" />
              </>
            )}
          </tr>
        </thead>
        <tbody>
          {filas.map((fila, i) => (
            <tr key={`${fila.fecha}-${fila.tipo}-${i}`}>
              <td className={estilos.numero}>{formatearDiaDe(fila.fecha)}</td>
              <td className={estilos.numero}>{horaDe(fila.fecha)}</td>
              <td>
                <span className={estilos.socio}>{fila.socio?.nombre_completo ?? "Socio eliminado"}</span>
                {completa && fila.socio && <span className={estilos.secundario}>DNI {fila.socio.dni}</span>}
              </td>
              <td>
                <span className={`${estilos.tipo} ${fila.tipo === "salida" ? estilos.salida : estilos.ingreso}`}>
                  {fila.tipo === "salida" ? "Salida" : "Ingreso"}
                </span>
              </td>
              <td>{fila.sede?.nombre ?? "—"}</td>
              {completa && (
                <>
                  <td className={estilos.secundarioCelda}>{fila.registrada_por || "—"}</td>
                  <td className={estilos.secundarioCelda}>{METODOS[fila.metodo] ?? "QR"}</td>
                  <td className={estilos.accion}>
                    {fila.socio && (
                      <Link
                        to={`${RUTAS.socios}?socio=${encodeURIComponent(fila.socio.identificador)}`}
                        className={estilos.ver}
                        aria-label={`Ver a ${fila.socio.nombre_completo}`}
                        title="Ver socio"
                      >
                        <IconoOjo tamano={18} />
                      </Link>
                    )}
                  </td>
                </>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
