import { IconoCheck } from "@/componentes/ui/Iconos";
import type { Opcion } from "@/tipos/maquinas";
import estilos from "./SelectorGrupos.module.css";

interface Props {
  opciones: readonly Opcion[];
  elegidos: readonly string[];
  maximo: number;
  onCambiar: (elegidos: string[]) => void;
  error?: string;
}

/** Grupos musculares secundarios como chips: se marcan y desmarcan; al llegar al máximo, los demás se bloquean. */
export function SelectorGrupos({ opciones, elegidos, maximo, onCambiar, error }: Props) {
  const lleno = elegidos.length >= maximo;

  function alternar(valor: string) {
    onCambiar(elegidos.includes(valor) ? elegidos.filter((v) => v !== valor) : [...elegidos, valor]);
  }

  return (
    <fieldset className={estilos.grupo}>
      <legend className={estilos.titulo}>
        También trabaja <span>(opcional, hasta {maximo})</span>
      </legend>
      <div className={estilos.chips}>
        {opciones.map((opcion) => {
          const marcado = elegidos.includes(opcion.valor);
          return (
            <button
              key={opcion.valor}
              type="button"
              className={`${estilos.chip} ${marcado ? estilos.marcado : ""}`}
              aria-pressed={marcado}
              disabled={!marcado && lleno}
              title={opcion.descripcion || undefined}
              onClick={() => alternar(opcion.valor)}
            >
              {marcado && <IconoCheck tamano={13} />}
              {opcion.texto}
            </button>
          );
        })}
      </div>
      {error ? (
        <p className={estilos.error}>{error}</p>
      ) : (
        <p className={estilos.ayuda}>Así la máquina también entra en las rutinas de esos grupos.</p>
      )}
    </fieldset>
  );
}
