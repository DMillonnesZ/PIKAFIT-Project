import { useEffect, useId, useRef, useState } from "react";
import { IconoChevronDerecha } from "@/componentes/ui/Iconos";
import { OPCIONES_DURACION } from "@/constantes/planes";
import type { UnidadDuracion } from "@/tipos/planes";
import campos from "@/componentes/sedes/CamposSede.module.css";
import estilos from "./SelectorDuracion.module.css";

interface Props {
  valor: number;
  unidad: UnidadDuracion;
  onCambiar: (duracion: number) => void;
  error?: string;
}

function texto(numero: number, unidad: UnidadDuracion): string {
  if (unidad === "dias") return numero === 1 ? "1 día" : `${numero} días`;
  return numero === 1 ? "1 mes" : `${numero} meses`;
}

/**
 * Duración del plan: el campo muestra "3 meses" y al pulsarlo se abre una cuadrícula con los números (meses de 1 a
 * 24, días del 1 al 31 y pases largos). Se cierra al elegir, con Esc o al pulsar fuera.
 */
export function SelectorDuracion({ valor, unidad, onCambiar, error }: Props) {
  const id = useId();
  const [abierto, setAbierto] = useState(false);
  const contenedor = useRef<HTMLDivElement>(null);
  const opciones = OPCIONES_DURACION[unidad];

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      if (!contenedor.current?.contains(evento.target as Node)) setAbierto(false);
    };
    const alTeclear = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") setAbierto(false);
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear);
    };
  }, [abierto]);

  return (
    <div ref={contenedor} className={`${campos.grupo} ${estilos.selector}`}>
      <div className={`${campos.caja} ${error ? campos.conError : ""}`}>
        <button
          id={id}
          type="button"
          className={`${campos.control} ${estilos.boton}`}
          aria-haspopup="listbox"
          aria-expanded={abierto}
          aria-invalid={error ? true : undefined}
          aria-describedby={error ? `${id}-error` : undefined}
          onClick={() => setAbierto(!abierto)}
        >
          {texto(valor, unidad)}
          <span className={`${estilos.flecha} ${abierto ? estilos.flechaAbierta : ""}`} aria-hidden="true">
            <IconoChevronDerecha tamano={16} />
          </span>
        </button>
        <label htmlFor={id} className={campos.etiqueta}>
          Duración
        </label>
      </div>
      {error && (
        <p id={`${id}-error`} className={`${campos.error} anim-entrar-arriba`}>
          {error}
        </p>
      )}

      {abierto && (
        <div className={estilos.panel} role="listbox" aria-label={unidad === "dias" ? "Días" : "Meses"}>
          <p className={estilos.titulo}>{unidad === "dias" ? "Días" : "Meses"}</p>
          <div className={estilos.cuadricula}>
            {opciones.map((numero) => (
              <button
                key={numero}
                type="button"
                role="option"
                aria-selected={numero === valor}
                className={`${estilos.opcion} ${numero === valor ? estilos.elegida : ""}`}
                onClick={() => {
                  onCambiar(numero);
                  setAbierto(false);
                }}
              >
                {numero}
              </button>
            ))}
          </div>
          {unidad === "meses" && <p className={estilos.pista}>12 = anual · 24 = dos años</p>}
        </div>
      )}
    </div>
  );
}
