import type { ReactNode, Ref } from "react";
import estilos from "./Boton.module.css";

interface Props {
  children: ReactNode;
  tipo?: "button" | "submit";
  /** primario: botón amarillo · peligro: botón rojo (acción que no se deshace) · enlace: texto amarillo · discreto: texto gris subrayado */
  variante?: "primario" | "peligro" | "enlace" | "discreto";
  /** compacto: botón primario de ancho automático y menor alto (acciones dentro de una sección) */
  tamano?: "normal" | "compacto";
  cargando?: boolean;
  deshabilitado?: boolean;
  icono?: ReactNode;
  onClick?: () => void;
  /** id del formulario que envía cuando el botón está fuera de él. */
  formulario?: string;
  /** Para darle el foco (por ejemplo, al abrir un aviso). */
  ref?: Ref<HTMLButtonElement>;
}

export function Boton({
  children,
  tipo = "button",
  variante = "primario",
  tamano = "normal",
  cargando = false,
  deshabilitado = false,
  icono,
  onClick,
  formulario,
  ref,
}: Props) {
  return (
    <button
      ref={ref}
      type={tipo}
      form={formulario}
      className={`${estilos.boton} ${estilos[variante]} ${tamano === "compacto" ? estilos.compacto : ""}`}
      disabled={deshabilitado || cargando}
      aria-busy={cargando || undefined}
      onClick={onClick}
    >
      {cargando ? <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" /> : icono}
      {children}
    </button>
  );
}