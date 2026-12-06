import type { ReactNode } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import estilos from "./SeccionParametros.module.css";

export interface AvisoSeccion {
  tipo: "exito" | "error";
  texto: string;
}

interface Props {
  titulo: string;
  /** Error general al guardar algún parámetro de esta sección. */
  aviso?: AvisoSeccion;
  /** Tarjetas de los parámetros (y la barra de RPE en Entrenamiento). */
  children: ReactNode;
}

/** Sección de la configuración: título y sus tarjetas. Se guarda desde la barra de cambios pendientes. */
export function SeccionParametros({ titulo, aviso, children }: Props) {
  return (
    <section className={estilos.seccion} aria-label={titulo}>
      <h2 className={estilos.titulo}>{titulo}</h2>
      {aviso && <Alerta tipo={aviso.tipo}>{aviso.texto}</Alerta>}
      <div className={estilos.tarjetas}>{children}</div>
    </section>
  );
}
