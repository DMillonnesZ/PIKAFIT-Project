import { IconoChevronDerecha, IconoPlanes } from "@/componentes/ui/Iconos";
import type { Plan } from "@/tipos/planes";
import { MiniaturaPlan } from "./MiniaturaPlan";
import estilos from "./TarjetaPlan.module.css";

interface Props {
  plan: Plan;
  elegido: boolean;
  onElegir: () => void;
}

/** Plan en la lista de la izquierda: icono o imagen, nombre, estado, descripción y precio por periodo. */
export function TarjetaPlan({ plan, elegido, onElegir }: Props) {
  return (
    <button
      type="button"
      className={`${estilos.tarjeta} ${elegido ? estilos.elegida : ""} ${plan.activo ? "" : estilos.inactivo}`}
      aria-current={elegido ? "true" : undefined}
      onClick={onElegir}
    >
      <MiniaturaPlan plan={plan} className={estilos.foto} claseVacia={estilos.sinFoto} tamanoIcono={22} />
      <span className={estilos.textos}>
        <span className={estilos.nombre}>{plan.nombre}</span>
        <span className={`${estilos.estado} ${plan.activo ? estilos.activo : ""}`}>
          <span className={estilos.punto} aria-hidden="true" />
          {plan.activo ? "Activo" : "Inactivo"}
        </span>
        {plan.descripcion && <span className={estilos.descripcion}>{plan.descripcion}</span>}
        <span className={estilos.precio}>
          <IconoPlanes tamano={13} />
          {plan.precio_texto}
          <span className={estilos.periodo}>/ {plan.periodo_texto}</span>
        </span>
      </span>
      <span className={estilos.flecha} aria-hidden="true">
        <IconoChevronDerecha tamano={16} />
      </span>
    </button>
  );
}
