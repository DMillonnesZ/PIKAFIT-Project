import { useState } from "react";
import { IconoCheck } from "./Iconos";
import estilos from "./Notificacion.module.css";

interface Props {
  titulo: string;
  mensaje: string;
  /** Milisegundos visible antes de salir sola (la barra inferior marca el tiempo restante). */
  duracion?: number;
  onCerrar: () => void;
}

/**
 * Notificación flotante de éxito: entra, se queda mientras la barra se vacía y sale sola.
 * Al pasar el mouse encima la barra se pausa. Para mostrar otra, el padre cambia su key.
 */
export function Notificacion({ titulo, mensaje, duracion = 4000, onCerrar }: Props) {
  const [saliendo, setSaliendo] = useState(false);

  return (
    <div
      role="status"
      aria-live="polite"
      className={`${estilos.notificacion} ${saliendo ? estilos.saliendo : ""}`}
      // Al terminar la animación de salida se avisa al padre para que la quite
      onAnimationEnd={(evento) => {
        if (saliendo && evento.target === evento.currentTarget) onCerrar();
      }}
    >
      <span className={estilos.icono}>
        <IconoCheck tamano={20} />
      </span>
      <div className={estilos.textos}>
        <p className={estilos.titulo}>{titulo}</p>
        <p className={estilos.mensaje}>{mensaje}</p>
      </div>
      <span
        className={estilos.progreso}
        style={{ animationDuration: `${duracion}ms` }}
        onAnimationEnd={() => setSaliendo(true)}
        aria-hidden="true"
      />
    </div>
  );
}
