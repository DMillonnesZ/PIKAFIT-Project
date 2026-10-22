import type { ReactNode } from "react";
import estilos from "./Boton.module.css";

interface Props {
  children: ReactNode;
  tipo?: "button" | "submit";
  /** primario: botón amarillo · enlace: texto amarillo · discreto: texto gris subrayado */
  variante?: "primario" | "enlace" | "discreto";
  cargando?: boolean;
  deshabilitado?: boolean;
  icono?: ReactNode;
  onClick?: () => void;
}

export function Boton({
  children,
  tipo = "button",
  variante = "primario",
  cargando = false,
  deshabilitado = false,
  icono,
  onClick,
}: Props) {
  return (
    <button
      type={tipo}
      className={`${estilos.boton} ${estilos[variante]}`}
      disabled={deshabilitado || cargando}
      aria-busy={cargando || undefined}
      onClick={onClick}
    >
      {cargando ? <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" /> : icono}
      {children}
    </button>
  );
}