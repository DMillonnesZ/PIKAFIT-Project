import type { CSSProperties } from "react";
import { Link } from "react-router-dom";
import { IconoRayo } from "@/componentes/ui/Iconos";
import estilos from "./TarjetaAccionRapida.module.css";

interface Props {
  titulo: string;
  texto: string;
  /** Sin ruta: el módulo aún no existe y el botón se muestra deshabilitado. */
  ruta?: string;
  retraso?: number;
}

/** Tarjeta amarilla con el atajo a la tarea más frecuente. */
export function TarjetaAccionRapida({ titulo, texto, ruta, retraso = 0 }: Props) {
  return (
    <article
      className={`${estilos.tarjeta} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
    >
      <span className={estilos.icono}>
        <IconoRayo tamano={30} />
      </span>
      <h2 className={estilos.titulo}>{titulo}</h2>
      <p className={estilos.texto}>{texto}</p>
      {ruta ? (
        <Link className={estilos.boton} to={ruta}>
          Ir ahora →
        </Link>
      ) : (
        <span className={`${estilos.boton} ${estilos.pendiente}`} aria-disabled="true">
          Próximamente
        </span>
      )}
    </article>
  );
}
