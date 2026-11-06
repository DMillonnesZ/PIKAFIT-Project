import { useEffect, useId, useRef, useState, type ReactNode } from "react";
import { IconoCheck } from "@/componentes/ui/Iconos";
import type { Opcion } from "@/tipos/maquinas";
import estilos from "./SelectorGrupos.module.css";

interface Props {
  etiqueta: string;
  opciones: readonly Opcion[];
  elegidos: readonly string[];
  maximo: number;
  onCambiar: (elegidos: string[]) => void;
  error?: string;
  /** Al final de la lista (ej. "+ Agregar grupo muscular" para la administración general). */
  pie?: ReactNode;
}

/**
 * Desplegable con casillas: se ve como los demás selectores y al abrirlo se marcan uno o varios. Al llegar al máximo,
 * los no marcados se bloquean. Se cierra al pulsar fuera o con Esc (sin cerrar el panel que lo contiene).
 */
export function SelectorGrupos({ etiqueta, opciones, elegidos, maximo, onCambiar, error, pie }: Props) {
  const [abierto, setAbierto] = useState(false);
  const contenedor = useRef<HTMLDivElement>(null);
  const id = useId();
  const lleno = elegidos.length >= maximo;
  const nombres = opciones.filter((opcion) => elegidos.includes(opcion.valor)).map((opcion) => opcion.texto);

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      if (!contenedor.current?.contains(evento.target as Node)) setAbierto(false);
    };
    document.addEventListener("pointerdown", alPulsar);
    return () => document.removeEventListener("pointerdown", alPulsar);
  }, [abierto]);

  function alternar(valor: string) {
    onCambiar(elegidos.includes(valor) ? elegidos.filter((v) => v !== valor) : [...elegidos, valor]);
  }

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
        aria-expanded={abierto}
        aria-controls={`${id}-lista`}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onClick={() => setAbierto((valor) => !valor)}
      >
        <span className={estilos.etiqueta}>{etiqueta}</span>
        <span className={estilos.valor}>{nombres.length ? nombres.join(", ") : "Elige uno o varios"}</span>
        <span className={estilos.flecha} aria-hidden="true" />
      </button>

      {abierto && (
        <div className={estilos.lista} id={`${id}-lista`}>
          <ul role="group" aria-label={etiqueta}>
            {opciones.map((opcion) => {
              const marcado = elegidos.includes(opcion.valor);
              return (
                <li key={opcion.valor}>
                  <label className={`${estilos.opcion} ${!marcado && lleno ? estilos.bloqueada : ""}`}>
                    <input
                      type="checkbox"
                      checked={marcado}
                      disabled={!marcado && lleno}
                      onChange={() => alternar(opcion.valor)}
                    />
                    <span className={estilos.casilla} aria-hidden="true">
                      {marcado && <IconoCheck tamano={12} />}
                    </span>
                    <span className={estilos.texto}>
                      {opcion.texto}
                      {opcion.descripcion && <small>{opcion.descripcion}</small>}
                    </span>
                  </label>
                </li>
              );
            })}
          </ul>
          <div className={estilos.pieLista}>
            <span className={estilos.cuenta}>
              {elegidos.length} de {maximo}
            </span>
            {pie}
          </div>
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
