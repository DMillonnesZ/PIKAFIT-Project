import type { CSSProperties } from "react";
import type { MapaHorario as Datos } from "@/tipos/reportes";
import estilos from "./MapaHorario.module.css";

interface Props {
  mapa: Datos;
  vacio?: string;
}

/** Mapa de calor: franjas horarias (filas) por día de la semana (columnas); más asistencias, más amarillo. */
export function MapaHorario({ mapa, vacio = "Sin asistencias en este rango." }: Props) {
  const maximo = Math.max(0, ...mapa.valores.flat());
  if (maximo === 0) return <p className={estilos.vacio}>{vacio}</p>;

  return (
    <div className={estilos.contenedor}>
      <div className={estilos.desplazable}>
        <table className={estilos.mapa}>
          <thead>
            <tr>
              <th scope="col" aria-label="Horario" />
              {mapa.dias.map((dia) => (
                <th key={dia} scope="col">
                  {dia}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {mapa.franjas.map((franja, fila) => (
              <tr key={franja}>
                <th scope="row">{franja}</th>
                {mapa.dias.map((dia, columna) => {
                  const valor = mapa.valores[fila]?.[columna] ?? 0;
                  const intensidad = valor / maximo;
                  return (
                    <td key={dia}>
                      <span
                        className={`${estilos.celda} ${intensidad > 0.55 ? estilos.celdaFuerte : ""} anim-saltar`}
                        // Las celdas se encienden en diagonal, de arriba a la izquierda hacia abajo a la derecha
                        style={
                          {
                            "--intensidad": valor ? 0.12 + intensidad * 0.88 : 0,
                            "--retraso": `${(fila + columna) * 30}ms`,
                          } as CSSProperties
                        }
                        title={`${dia} ${franja}: ${valor} ${valor === 1 ? "asistencia" : "asistencias"}`}
                      >
                        {valor || ""}
                      </span>
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className={estilos.leyenda} aria-hidden="true">
        <span>Menos</span>
        <span className={estilos.escala} />
        <span>Más</span>
      </div>
    </div>
  );
}
