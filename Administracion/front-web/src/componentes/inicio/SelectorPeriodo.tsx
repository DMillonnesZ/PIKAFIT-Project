import estilos from "./SelectorPeriodo.module.css";

export interface OpcionPeriodo<T> {
  valor: T;
  texto: string;
}

interface Props<T> {
  opciones: readonly OpcionPeriodo<T>[];
  valor: T;
  deshabilitado?: boolean;
  onCambiar: (periodo: T) => void;
}

/** Píldoras para elegir el periodo de la gráfica. */
export function SelectorPeriodo<T extends string | number>({
  opciones,
  valor,
  deshabilitado = false,
  onCambiar,
}: Props<T>) {
  return (
    <div className={estilos.selector} role="group" aria-label="Periodo">
      {opciones.map((periodo) => (
        <button
          key={periodo.valor}
          type="button"
          className={`${estilos.opcion} ${periodo.valor === valor ? estilos.activa : ""}`}
          aria-pressed={periodo.valor === valor}
          disabled={deshabilitado}
          onClick={() => onCambiar(periodo.valor)}
        >
          {periodo.texto}
        </button>
      ))}
    </div>
  );
}
