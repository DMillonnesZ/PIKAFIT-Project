import type { Plan } from "@/tipos/planes";
import { finDeMembresia, formatearDia } from "@/utils/tiempo";
import estilos from "./FechasMembresia.module.css";

interface Props {
  plan: Plan | undefined;
  /** "AAAA-MM-DD": lo pone el sistema (hoy al registrar; al renovar, al día siguiente del fin actual o hoy). */
  inicio: string;
}

/**
 * Fechas de la membresía, solo para ver: ninguna se elige. El back las vuelve a calcular igual al guardar.
 * La renovación toca al terminar la duración del plan.
 */
export function FechasMembresia({ plan, inicio }: Props) {
  const renovacion = plan && inicio ? finDeMembresia(inicio, plan.duracion, plan.unidad_duracion) : null;
  return (
    <div className={estilos.fechas} aria-live="polite">
      <div className={estilos.caja}>
        <span className={estilos.etiqueta}>Fecha de inicio</span>
        <strong className={estilos.valor}>{inicio ? formatearDia(inicio) : "—"}</strong>
      </div>
      <div className={estilos.caja}>
        <span className={estilos.etiqueta}>Fecha de renovación</span>
        <strong className={estilos.valor}>{renovacion ? formatearDia(renovacion) : "—"}</strong>
      </div>
    </div>
  );
}
