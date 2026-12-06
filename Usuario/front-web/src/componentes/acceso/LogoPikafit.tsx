import type { CSSProperties } from "react";
import estilos from "./LogoPikafit.module.css";

const LETRAS = ["P", "I", "K", "A"];

interface Props {
  /** Letras que caen, FIT que se enciende como neón y el trazo que se dibuja debajo. */
  animado?: boolean;
  /** oscuro: sobre el gimnasio (PIKA blanco) · claro: sobre fondo blanco (PIKA negro, FIT con contorno) */
  tema?: "oscuro" | "claro";
  /** grande: pantallas de acceso · barra: barra superior del espacio del socio */
  tamano?: "grande" | "barra";
}

export function LogoPikafit({ animado = true, tema = "oscuro", tamano = "grande" }: Props) {
  return (
    <p
      className={`${estilos.logo} ${tema === "claro" ? estilos.claro : ""} ${tamano === "barra" ? estilos.barra : ""}`}
      role="img"
      aria-label="PikaFit"
    >
      {LETRAS.map((letra, i) => (
        <span
          key={letra}
          aria-hidden="true"
          className={animado ? "anim-letra-caer" : undefined}
          style={{ "--retraso": `${i * 60}ms` } as CSSProperties}
        >
          {letra}
        </span>
      ))}
      <span
        aria-hidden="true"
        className={`${estilos.fit} ${animado ? "anim-neon" : ""}`}
        style={{ "--retraso": "380ms" } as CSSProperties}
      >
        FIT
      </span>

      {/* Trazo amarillo debajo: fino a la izquierda y grueso a la derecha, como un golpe de pincel */}
      <svg
        className={`${estilos.trazo} ${animado ? estilos.trazoAnimado : ""}`}
        viewBox="0 0 200 14"
        preserveAspectRatio="none"
        aria-hidden="true"
      >
        <path d="M4 11 C 60 10.5, 130 8, 198 2 L 196 8 C 130 12, 60 13, 4 11 Z" fill="currentColor" />
      </svg>
    </p>
  );
}
