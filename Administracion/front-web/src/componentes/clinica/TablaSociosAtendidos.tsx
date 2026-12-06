import type { SocioAtendido } from "@/tipos/panelClinica";
import { iniciales } from "@/utils/nombres";
import { formatearFechaHora } from "@/utils/tiempo";
import estilos from "./TablaSociosAtendidos.module.css";

interface Props {
  filas: readonly SocioAtendido[];
  vacio: string;
  cargando: boolean;
  onVerVisitas: (fila: SocioAtendido) => void;
}

/** Un renglón por socio atendido: cuántas veces vino y cuándo fue su última visita. */
export function TablaSociosAtendidos({ filas, vacio, cargando, onVerVisitas }: Props) {
  if (filas.length === 0) return <p className={estilos.vacio}>{cargando ? "Cargando…" : vacio}</p>;
  return (
    <div className={`${estilos.desplazable} ${cargando ? estilos.cargando : ""}`}>
      <table className={estilos.tabla}>
        <thead>
          <tr>
            <th scope="col">Socio</th>
            <th scope="col">Visitas</th>
            <th scope="col">Última visita</th>
            <th scope="col">
              <span className="solo-lectores">Acciones</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {filas.map((fila) => (
            <tr key={fila.socio?.identificador ?? fila.ultima_visita}>
              <td>
                <span className={estilos.persona}>
                  <span className={estilos.avatar} aria-hidden="true">
                    {fila.socio ? iniciales(fila.socio.nombre_completo) : "?"}
                  </span>
                  <span>
                    <span className={estilos.nombre}>{fila.socio?.nombre_completo ?? "Socio eliminado"}</span>
                    {fila.socio && <span className={estilos.secundario}>DNI {fila.socio.dni}</span>}
                  </span>
                </span>
              </td>
              <td className={estilos.numero}>
                <span className={estilos.visitas}>{fila.visitas}</span>
              </td>
              <td className={estilos.numero}>{formatearFechaHora(fila.ultima_visita)}</td>
              <td className={estilos.accion}>
                {fila.socio && (
                  <button type="button" className={estilos.ver} onClick={() => onVerVisitas(fila)}>
                    Ver visitas
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
