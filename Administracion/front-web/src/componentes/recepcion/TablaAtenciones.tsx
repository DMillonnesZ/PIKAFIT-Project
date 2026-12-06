import type { Atencion } from "@/tipos/recepcion";
import { formatearDiaDe, horaDe } from "@/utils/tiempo";
import estilos from "./TablaAtenciones.module.css";

interface Props {
  filas: readonly Atencion[];
  /** Historial: agrega la hora en que pidió la atención. */
  completa?: boolean;
  /** false: las visitas de un solo socio (no se repite su nombre en cada fila). */
  conSocio?: boolean;
  vacio: string;
  cargando?: boolean;
}

/** Atenciones registradas: fecha y hora en que el socio escaneó, el socio y quién generó el QR. */
export function TablaAtenciones({ filas, completa = false, conSocio = true, vacio, cargando = false }: Props) {
  if (filas.length === 0) return <p className={estilos.vacio}>{cargando ? "Cargando…" : vacio}</p>;
  return (
    <div className={`${estilos.desplazable} ${cargando ? estilos.cargando : ""}`}>
      <table className={estilos.tabla}>
        <thead>
          <tr>
            <th scope="col">Fecha</th>
            <th scope="col">Hora</th>
            {conSocio && <th scope="col">Socio</th>}
            {completa && <th scope="col">Pidió</th>}
            <th scope="col">Estado</th>
            <th scope="col">Atendió</th>
          </tr>
        </thead>
        <tbody>
          {filas.map((fila) => {
            const momento = fila.atendida_en ?? fila.creada_en;
            return (
              <tr key={fila.codigo}>
                <td className={estilos.numero}>{formatearDiaDe(momento)}</td>
                <td className={estilos.numero}>{horaDe(momento)}</td>
                {conSocio && (
                  <td>
                    <span className={estilos.socio}>{fila.socio?.nombre_completo ?? "Socio eliminado"}</span>
                    {fila.socio && <span className={estilos.secundario}>DNI {fila.socio.dni}</span>}
                  </td>
                )}
                {completa && <td className={estilos.numero}>{horaDe(fila.creada_en)}</td>}
                <td>
                  <span className={estilos.estado}>Atendida</span>
                </td>
                <td className={estilos.tenue}>{fila.atendida_por ?? "—"}</td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
