import type { Plan } from "@/tipos/planes";
import { finDeMembresia, formatearDia } from "@/utils/tiempo";
import estilos from "./FinSegunPlan.module.css";

interface Props {
  plan: Plan | undefined;
  /** "AAAA-MM-DD"; vacío: aún no hay inicio. */
  inicio: string;
}

/** Fin de la membresía: no se elige, lo pone la duración del plan (el back lo calcula igual al guardar). */
export function FinSegunPlan({ plan, inicio }: Props) {
  return (
    <div className={estilos.caja} aria-live="polite">
      <span className={estilos.etiqueta}>Vence el</span>
      <strong className={estilos.valor}>
        {plan && inicio ? formatearDia(finDeMembresia(inicio, plan.duracion, plan.unidad_duracion)) : "—"}
      </strong>
      <span className={estilos.ayuda}>{plan ? `Según el plan: ${plan.duracion_texto}.` : "Elige el plan."}</span>
    </div>
  );
}
