import { useId, type ReactNode } from "react";
import estilos from "./CampoTexto.module.css";

export interface PropsCampoTexto {
  /** Título del campo: se ve dentro y sube a la línea de arriba al escribir. */
  etiqueta: string;
  valor: string;
  onCambiar: (valor: string) => void;
  tipo?: "text" | "email" | "password";
  /** Pista que aparece al enfocar el campo vacío (ej. "Escribe tu nueva contraseña"). */
  pista?: string;
  icono?: ReactNode;
  /** Elemento a la derecha del campo (el botón del ojo). */
  accion?: ReactNode;
  error?: string;
  autoComplete?: string;
  autoFocus?: boolean;
  /** Al salir del campo (ej. ubicar en el mapa la dirección escrita). */
  onSalir?: () => void;
  /** Texto fijo antes del valor (el +51 del teléfono). */
  prefijo?: string;
  maxLength?: number;
  inputMode?: "text" | "numeric" | "email" | "tel";
}

export function CampoTexto({
  etiqueta,
  valor,
  onCambiar,
  tipo = "text",
  pista,
  icono,
  accion,
  error,
  autoComplete,
  autoFocus,
  onSalir,
  prefijo,
  maxLength,
  inputMode,
}: PropsCampoTexto) {
  const id = useId();
  const idError = `${id}-error`;
  const clases = [estilos.campo, error && estilos.conError, accion && estilos.conAccion]
    .filter(Boolean)
    .join(" ");

  return (
    <div className={estilos.grupo}>
      <div className={clases}>
        {icono && (
          <span className={estilos.icono} aria-hidden="true">
            {icono}
          </span>
        )}
        {prefijo && (
          <span className={estilos.prefijo} aria-hidden="true">
            {prefijo}
          </span>
        )}
        <div className={estilos.zona}>
          <input
            id={id}
            className={estilos.entrada}
            type={tipo}
            value={valor}
            // El espacio permite saber con CSS si el campo está vacío (:placeholder-shown)
            placeholder={pista ?? " "}
            autoComplete={autoComplete}
            autoFocus={autoFocus}
            maxLength={maxLength}
            inputMode={inputMode}
            aria-invalid={error ? true : undefined}
            aria-describedby={error ? idError : undefined}
            onChange={(e) => onCambiar(e.target.value)}
            onBlur={onSalir}
          />
          <label htmlFor={id} className={estilos.etiqueta}>
            {etiqueta}
          </label>
        </div>
        {accion}
      </div>
      {error && (
        <p id={idError} className={`${estilos.error} anim-entrar-arriba`}>
          {error}
        </p>
      )}
    </div>
  );
}