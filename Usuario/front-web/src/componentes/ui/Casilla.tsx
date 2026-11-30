import type { ReactNode } from "react";
import estilos from "./Casilla.module.css";

interface Props {
  marcada: boolean;
  onCambiar: (marcada: boolean) => void;
  children: ReactNode;
  /** Mensaje rojo debajo (por ejemplo, "Debes aceptar los términos…"). */
  error?: string;
}

/** Casilla de verificación con su texto al lado; todo el texto es clicable. */
export function Casilla({ marcada, onCambiar, children, error }: Props) {
  return (
    <div className={estilos.grupo}>
      <label className={`${estilos.casilla} ${error ? estilos.conError : ""}`}>
        <input
          type="checkbox"
          checked={marcada}
          onChange={(evento) => onCambiar(evento.target.checked)}
          aria-invalid={Boolean(error)}
        />
        <span className={estilos.marca} aria-hidden="true">
          <svg viewBox="0 0 16 16">
            <path d="M3.5 8.5l3 3 6-7" />
          </svg>
        </span>
        <span className={estilos.texto}>{children}</span>
      </label>
      {error && (
        <p className={estilos.error} role="alert">
          {error}
        </p>
      )}
    </div>
  );
}
