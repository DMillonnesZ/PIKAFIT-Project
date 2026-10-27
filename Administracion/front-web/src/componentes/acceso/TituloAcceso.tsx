import type { ReactNode } from "react";
import estilos from "./TituloAcceso.module.css";

interface Props {
  /** Parte blanca del título (opcional). */
  texto?: string;
  /** Palabra en amarillo, al final del título. */
  resaltado: string;
  descripcion?: ReactNode;
  /** Centra el título y la descripción, sin la barra amarilla (pantallas de confirmación). */
  centrado?: boolean;
}

/** Título de las pantallas del acceso: "Inicia sesión", "Recuperar contraseña"… */
export function TituloAcceso({ texto, resaltado, descripcion, centrado = false }: Props) {
  return (
    <div className={`${estilos.encabezado} ${centrado ? estilos.centrado : ""}`}>
      <h1 className={estilos.titulo}>
        {texto && <>{texto} </>}
        <span className={estilos.resaltado}>{resaltado}</span>
      </h1>
      {descripcion && <p className={estilos.descripcion}>{descripcion}</p>}
    </div>
  );
}