import estilos from "./BarraRpe.module.css";

interface Props {
  /** Valores del formulario (pueden estar sin guardar); null si el campo no tiene un número. */
  sobrecarga: number | null;
  descarga: number | null;
}

const ESCALA = Array.from({ length: 10 }, (_, indice) => indice + 1);

type Zona = "sobrecarga" | "mantenimiento" | "descarga";

function zonaDe(rpe: number, sobrecarga: number, descarga: number): Zona {
  if (rpe <= sobrecarga) return "sobrecarga";
  if (rpe >= descarga) return "descarga";
  return "mantenimiento";
}

function rango(desde: number, hasta: number): string {
  return desde === hasta ? `${desde}` : `${desde} a ${hasta}`;
}

/** Escala de RPE del 1 al 10 con las tres zonas que arman los dos umbrales. Se actualiza mientras se escribe. */
export function BarraRpe({ sobrecarga, descarga }: Props) {
  const valida =
    sobrecarga !== null && descarga !== null && sobrecarga >= 1 && descarga <= 10 && sobrecarga < descarga;

  return (
    <article className={estilos.barra} aria-label="Zonas de RPE semanal">
      <p className={estilos.titulo}>Zonas de RPE semanal</p>

      <div className={estilos.escala}>
        {ESCALA.map((rpe) => (
          <div
            key={rpe}
            className={`${estilos.celda} ${valida ? estilos[zonaDe(rpe, sobrecarga, descarga)] : ""}`}
          >
            {rpe}
          </div>
        ))}
      </div>

      {valida ? (
        <ul className={estilos.leyenda}>
          <li>
            <span className={`${estilos.punto} ${estilos.sobrecarga}`} /> Sube la carga · RPE {rango(1, sobrecarga)}
          </li>
          {descarga - sobrecarga > 1 && (
            <li>
              <span className={`${estilos.punto} ${estilos.mantenimiento}`} /> Mantiene · RPE{" "}
              {rango(sobrecarga + 1, descarga - 1)}
            </li>
          )}
          <li>
            <span className={`${estilos.punto} ${estilos.descarga}`} /> Baja la carga · RPE {rango(descarga, 10)}
          </li>
        </ul>
      ) : (
        <p className={estilos.aviso}>El RPE para sobrecarga debe ser menor que el RPE para descarga.</p>
      )}
    </article>
  );
}
