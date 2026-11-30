import { useEffect, useId, useRef, type CSSProperties } from "react";
import { IconoCalendario, IconoDni, IconoQr, IconoSubir } from "@/componentes/ui/Iconos";
import { sonarAvance } from "@/utils/sonido";
import estilos from "./ProgresoChequeo.module.css";

/** Los pasos del chequeo general: texto corto a la vista y la explicación al pasar el mouse. */
const PASOS = [
  { corto: "Pedir", info: "Elige una clínica y pide tu atención para hoy.", Icono: IconoCalendario },
  { corto: "Recepción", info: "Ve a la recepción de la clínica con tu DNI.", Icono: IconoDni },
  { corto: "Escanear QR", info: "Escanea con la app PikaFit el QR que te muestren.", Icono: IconoQr },
  { corto: "Resultados", info: "Sube en PDF los resultados que te entregó la clínica.", Icono: IconoSubir },
] as const;

interface Props {
  /** Paso en el que está el socio (0 a 3); 4 cuando ya terminó todo. */
  actual: number;
}

/**
 * Avance del chequeo como una línea de pasos: los hechos en verde y el actual resaltado. La línea llega solo hasta la
 * mitad del camino al paso actual (aún no lo completa); al completarlo, el círculo pasa a verde. Suena al avanzar.
 */
export function ProgresoChequeo({ actual }: Props) {
  const id = useId();
  const ultimo = PASOS.length - 1;
  const anterior = useRef(actual);
  // Mitad del tramo entre el último paso hecho y el actual; todo listo: la línea completa
  const avance = actual > ultimo ? "100%" : `${(Math.max(0, actual - 0.5) / ultimo) * 100}%`;

  useEffect(() => {
    if (actual > anterior.current) sonarAvance();
    anterior.current = actual;
  }, [actual]);

  return (
    <div className={estilos.pasos} style={{ "--avance": avance } as CSSProperties}>
      <span className={estilos.riel} aria-hidden="true">
        <span className={estilos.relleno} />
        {actual > 0 && actual <= ultimo && (
          <span className={estilos.bola}>
            {/* Al cambiar de paso, la bola vuelve a saltar */}
            <span key={actual} className={estilos.salto} />
          </span>
        )}
      </span>
      <ol className={estilos.lista} aria-label="Tu chequeo general">
        {PASOS.map(({ corto, info, Icono }, indice) => {
          const estado = indice < actual ? "hecho" : indice === actual ? "actual" : "pendiente";
          return (
            <li
              key={corto}
              className={`${estilos.paso} ${estilos[estado] ?? ""}`}
              tabIndex={0}
              aria-current={estado === "actual" ? "step" : undefined}
              aria-describedby={`${id}-${indice}`}
            >
              <span className={estilos.circulo}>
                <Icono tamano={18} />
              </span>
              <span className={estilos.nombre}>{corto}</span>
              <span id={`${id}-${indice}`} role="tooltip" className={estilos.globo}>
                {estado === "hecho" ? "Listo. " : ""}
                {info}
              </span>
            </li>
          );
        })}
      </ol>
    </div>
  );
}
