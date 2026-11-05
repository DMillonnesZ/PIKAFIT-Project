import type { Periodo } from "@/tipos/panel";
import estilos from "./SelectorPeriodo.module.css";

const PERIODOS: readonly { valor: Periodo; texto: string }[] = [
  { valor: "30_dias", texto: "Últimos 30 días" },
  { valor: "3_meses", texto: "Últimos 3 meses" },
  { valor: "1_anio", texto: "Último año" },
];

interface Props {
  valor: Periodo;
  deshabilitado?: boolean;
  onCambiar: (periodo: Periodo) => void;
}

/** Píldoras para elegir el periodo de la gráfica. */
export function SelectorPeriodo({ valor, deshabilitado = false, onCambiar }: Props) {
  return (
    <div className={estilos.selector} role="group" aria-label="Periodo">
      {PERIODOS.map((periodo) => (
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
