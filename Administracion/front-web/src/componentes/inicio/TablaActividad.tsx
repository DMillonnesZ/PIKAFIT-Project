import { IconoReloj } from "@/componentes/ui/Iconos";
import type { EventoActividad } from "@/tipos/panel";
import { iniciales } from "@/utils/nombres";
import { formatearHace } from "@/utils/tiempo";
import { EstadoVacio } from "./EstadoVacio";
import estilos from "./TablaActividad.module.css";

interface Props {
  eventos: readonly EventoActividad[];
  vacio: string;
}

/** Últimos eventos de la bitácora: quién, qué y hace cuánto. */
export function TablaActividad({ eventos, vacio }: Props) {
  if (eventos.length === 0) return <EstadoVacio Icono={IconoReloj} texto={vacio} />;

  return (
    <div className={estilos.desplazable}>
      <table className={estilos.tabla}>
        <thead>
          <tr>
            <th scope="col">Responsable</th>
            <th scope="col">Acción</th>
            <th scope="col">Fecha</th>
          </tr>
        </thead>
        <tbody>
          {eventos.map((evento, i) => (
            <tr key={`${evento.fecha}-${i}`}>
              <td>
                <span className={estilos.persona}>
                  <span className={estilos.avatar} aria-hidden="true">
                    {iniciales(evento.responsable)}
                  </span>
                  {evento.responsable}
                </span>
              </td>
              <td className={estilos.accion}>{evento.accion}</td>
              <td className={estilos.fecha}>
                <time dateTime={evento.fecha}>{formatearHace(evento.fecha)}</time>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
