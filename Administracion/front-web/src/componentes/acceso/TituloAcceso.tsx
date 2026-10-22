import type { ReactNode } from "react";
import estilos from "./TituloAcceso.module.css";

interface Props {
  /** Parte blanca del título (opcional). */
  texto?: string;
  /** Palabra en amarillo, al final del título. */
  resaltado: string;
  descripcion?: ReactNode;
}

/** Título de las pantallas del acceso: "Inicia sesión", "Recuperar contraseña"… */
export function TituloAcceso({ texto, resaltado, descripcion }: Props) {
  return (
    <div className={estilos.encabezado}>
      <h1 className={estilos.titulo}>
        {texto && <>{texto} </>}
        <span className={estilos.resaltado}>{resaltado}</span>
      </h1>
      {descripcion && <p className={estilos.descripcion}>{descripcion}</p>}
    </div>
  );
}