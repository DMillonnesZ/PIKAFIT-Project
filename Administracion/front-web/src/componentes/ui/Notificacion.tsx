import { useState } from "react";
import { IconoCheck, IconoInfo } from "./Iconos";
import estilos from "./Notificacion.module.css";

interface Props {
  titulo: string;
  mensaje: string;
  /** exito: check amarillo · error: aviso rojo (una acción que no se pudo hacer) */
  tipo?: "exito" | "error";
  /** Milisegundos visible antes de salir sola (la barra inferior marca el tiempo restante). */
  duracion?: number;
  onCerrar: () => void;
}

/**
 * Notificación flotante (éxito o error): entra, se queda mientras la barra se vacía y sale sola.
 * Al pasar el mouse encima la barra se pausa. Para mostrar otra, el padre cambia su key.
 */
export function Notificacion({ titulo, mensaje, tipo = "exito", duracion = 4000, onCerrar }: Props) {
  const [saliendo, setSaliendo] = useState(false);

  return (
    <div
      role={tipo === "error" ? "alert" : "status"}
      aria-live={tipo === "error" ? "assertive" : "polite"}
      className={`${estilos.notificacion} ${tipo === "error" ? estilos.error : ""} ${saliendo ? estilos.saliendo : ""}`}
      // Al terminar la animación de salida se avisa al padre para que la quite
      onAnimationEnd={(evento) => {
        if (saliendo && evento.target === evento.currentTarget) onCerrar();
      }}
    >
      <span className={estilos.icono}>
        {tipo === "error" ? <IconoInfo tamano={20} /> : <IconoCheck tamano={20} />}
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
