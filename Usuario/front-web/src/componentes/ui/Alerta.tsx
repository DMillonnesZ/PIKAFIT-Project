import type { ReactNode } from "react";
import estilos from "./Alerta.module.css";

interface Props {
  /** error: rojo · aviso: amarillo · exito: verde */
  tipo?: "error" | "aviso" | "exito";
  children: ReactNode;
}

export function Alerta({ tipo = "error", children }: Props) {
  return (
    <div
      role={tipo === "error" ? "alert" : "status"}
      className={`${estilos.alerta} ${estilos[tipo]} anim-entrar-arriba`}
    >
      {children}
    </div>
  );
}