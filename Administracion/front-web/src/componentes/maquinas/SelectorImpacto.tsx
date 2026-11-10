import { useEffect, useId, useRef, useState } from "react";
import { IconoCheck } from "@/componentes/ui/Iconos";
import type { ImpactoMaquina, Opcion } from "@/tipos/maquinas";
import estilos from "./SelectorGrupos.module.css";

interface Props {
  opciones: readonly Opcion[];
  valor: ImpactoMaquina | "";
  onCambiar: (valor: ImpactoMaquina) => void;
  error?: string;
}

/**
 * Nivel de impacto con el mismo desplegable que Grupos musculares: cada opción muestra su nombre y, debajo y en gris,
 * qué significa. Se elige una y la lista se cierra.
 */
export function SelectorImpacto({ opciones, valor, onCambiar, error }: Props) {
  const [abierto, setAbierto] = useState(false);
  const contenedor = useRef<HTMLDivElement>(null);
  const id = useId();
  const elegida = opciones.find((opcion) => opcion.valor === valor);

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      if (!contenedor.current?.contains(evento.target as Node)) setAbierto(false);
    };
    document.addEventListener("pointerdown", alPulsar);
    return () => document.removeEventListener("pointerdown", alPulsar);
  }, [abierto]);

  return (
    <div
      className={estilos.grupo}
      ref={contenedor}
      onKeyDown={(evento) => {
        if (evento.key === "Escape" && abierto) {
          evento.preventDefault(); // cierra la lista, no el panel
          evento.stopPropagation();
          setAbierto(false);
        }
      }}
    >
      <button
        type="button"
        className={`${estilos.caja} ${error ? estilos.conError : ""} ${abierto ? estilos.abierta : ""}`}
        aria-haspopup="listbox"
        aria-expanded={abierto}
        aria-controls={`${id}-lista`}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onClick={() => setAbierto((actual) => !actual)}
      >
        <span className={estilos.etiqueta}>Nivel de impacto</span>
        <span className={estilos.valor}>{elegida?.texto ?? "Elige el nivel de impacto"}</span>
        <span className={estilos.flecha} aria-hidden="true" />
      </button>

      {abierto && (
        <div className={estilos.lista} id={`${id}-lista`}>
          <ul role="listbox" aria-label="Nivel de impacto">
            {opciones.map((opcion) => {
              const marcada = opcion.valor === valor;
              return (
                <li key={opcion.valor} role="option" aria-selected={marcada}>
                  <button
                    type="button"
                    className={`${estilos.opcion} ${estilos.opcionBoton}`}
                    onClick={() => {
                      onCambiar(opcion.valor as ImpactoMaquina);
                      setAbierto(false);
                    }}
                  >
                    <span className={`${estilos.casilla} ${estilos.radio} ${marcada ? estilos.marcada : ""}`}>
                      {marcada && <IconoCheck tamano={12} />}
                    </span>
                    <span className={estilos.texto}>
                      {opcion.texto}
                      {opcion.descripcion && <small>{opcion.descripcion}</small>}
                    </span>
                  </button>
                </li>
              );
            })}
          </ul>
        </div>
      )}

      {error && (
        <p id={`${id}-error`} className={`${estilos.error} anim-entrar-arriba`}>
          {error}
        </p>
      )}
    </div>
  );
}
