import { useEffect, useId, useRef, useState, type ReactNode } from "react";
import { IconoInfo } from "./Iconos";
import estilos from "./Ayuda.module.css";

interface Props {
  /** Lo que lee el lector de pantalla en el botón: "Qué es Subir resultados". */
  etiqueta: string;
  children: ReactNode;
}

/** Ícono de información que al presionarlo muestra una explicación corta. Se cierra con Esc o al pulsar fuera. */
export function Ayuda({ etiqueta, children }: Props) {
  const [abierta, setAbierta] = useState(false);
  const caja = useRef<HTMLSpanElement>(null);
  const id = useId();

  useEffect(() => {
    if (!abierta) return;
    const alPulsar = (evento: PointerEvent) => {
      if (!caja.current?.contains(evento.target as Node)) setAbierta(false);
    };
    const alTeclear = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") setAbierta(false);
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear);
    };
  }, [abierta]);

  return (
    <span ref={caja} className={estilos.caja}>
      <button
        type="button"
        className={`${estilos.boton} ${abierta ? estilos.activo : ""}`}
        aria-label={etiqueta}
        aria-expanded={abierta}
        aria-controls={abierta ? id : undefined}
        onClick={(evento) => {
          evento.stopPropagation();
          setAbierta((valor) => !valor);
        }}
      >
        <IconoInfo />
      </button>
      {abierta && (
        <span id={id} role="tooltip" className={`${estilos.globo} anim-entrar-arriba`}>
          {children}
        </span>
      )}
    </span>
  );
}
