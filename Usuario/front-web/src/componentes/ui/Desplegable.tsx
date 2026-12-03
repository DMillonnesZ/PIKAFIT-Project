import { useEffect, useId, useRef, useState, type ReactNode } from "react";
import estilos from "./Desplegable.module.css";

interface Props {
  /** Contenido del botón (ícono y texto). */
  boton: ReactNode;
  /** Para los lectores de pantalla: "Ordenar clínicas". */
  etiqueta: string;
  /** El botón se resalta (hay algo elegido distinto de lo normal). */
  marcado?: boolean;
  /** Recibe cerrar() para las opciones que cierran el panel al elegirse. */
  children: (cerrar: () => void) => ReactNode;
}

/** Botón que abre un panel debajo (alineado a su borde derecho); se cierra con Esc o al tocar fuera. */
export function Desplegable({ boton, etiqueta, marcado = false, children }: Props) {
  const [abierto, setAbierto] = useState(false);
  const caja = useRef<HTMLDivElement>(null);
  const id = useId();

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      if (!caja.current?.contains(evento.target as Node)) setAbierto(false);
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
    <div ref={caja} className={estilos.caja}>
      <button
        type="button"
        className={`${estilos.boton} ${abierto || marcado ? estilos.activo : ""}`}
        aria-label={etiqueta}
        aria-expanded={abierto}
        aria-controls={abierto ? id : undefined}
        onClick={() => setAbierto((valor) => !valor)}
      >
        {boton}
      </button>
      {abierto && (
        <div id={id} className={estilos.panel} role="dialog" aria-label={etiqueta}>
          {children(() => setAbierto(false))}
        </div>
      )}
    </div>
  );
}
