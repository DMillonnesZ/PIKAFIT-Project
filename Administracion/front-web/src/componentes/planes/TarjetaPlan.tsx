import { IconoChevronDerecha, IconoPlanes } from "@/componentes/ui/Iconos";
import type { Plan } from "@/tipos/planes";
import estilos from "./TarjetaPlan.module.css";

interface Props {
  plan: Plan;
  elegido: boolean;
  onElegir: () => void;
}

/** Plan en la lista de la izquierda: foto, nombre, estado, descripción y precio por periodo. */
export function TarjetaPlan({ plan, elegido, onElegir }: Props) {
  return (
    <button
      type="button"
      className={`${estilos.tarjeta} ${elegido ? estilos.elegida : ""} ${plan.activo ? "" : estilos.inactivo}`}
      aria-current={elegido ? "true" : undefined}
      onClick={onElegir}
    >
      {plan.foto_url ? (
        <img className={estilos.foto} src={plan.foto_url} alt="" loading="lazy" />
      ) : (
        <span className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
          <IconoPlanes tamano={22} />
        </span>
      )}
      <span className={estilos.textos}>
        <span className={estilos.nombre}>{plan.nombre}</span>
        <span className={`${estilos.estado} ${plan.activo ? estilos.activo : ""}`}>
          <span className={estilos.punto} aria-hidden="true" />
          {plan.activo ? "Activo" : "Inactivo"}
        </span>
        {plan.descripcion && <span className={estilos.descripcion}>{plan.descripcion}</span>}
        <span className={estilos.precio}>
          <IconoPlanes tamano={13} />
          {plan.precio_texto} / {plan.periodo_texto}
        </span>
      </span>
      <span className={estilos.flecha} aria-hidden="true">
        <IconoChevronDerecha tamano={16} />
      </span>
    </button>
  );
}
