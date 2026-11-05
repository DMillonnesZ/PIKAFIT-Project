import type { ComponentType } from "react";
import type { PropsIcono } from "@/componentes/ui/Iconos";
import estilos from "./EstadoVacio.module.css";

interface Props {
  Icono: ComponentType<PropsIcono>;
  texto: string;
}

/** Bloque sin datos todavía (su módulo aún no existe o no hay registros). */
export function EstadoVacio({ Icono, texto }: Props) {
  return (
    <div className={estilos.vacio}>
      <span className={estilos.icono}>
        <Icono tamano={22} />
      </span>
      <p className={estilos.texto}>{texto}</p>
    </div>
  );
}
