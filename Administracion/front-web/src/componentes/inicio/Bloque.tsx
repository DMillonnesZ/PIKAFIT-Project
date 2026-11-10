import { useId, type CSSProperties, type ReactNode } from "react";
import { Link } from "react-router-dom";
import estilos from "./Bloque.module.css";

interface Props {
  titulo: string;
  /** A la derecha del título: "Ver todo", el selector de periodo… */
  accion?: ReactNode;
  /** Posición en la cuadrícula de Inicio (clase del módulo de la página). */
  className?: string;
  /** Retraso de la animación de entrada, para que los bloques aparezcan en cascada. */
  retraso?: number;
  children: ReactNode;
}

/** Tarjeta oscura con título: la base de todos los bloques de Inicio. */
export function Bloque({ titulo, accion, className = "", retraso = 0, children }: Props) {
  const id = useId();
  return (
    <section
      className={`${estilos.bloque} ${className} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
      aria-labelledby={id}
    >
      <header className={estilos.cabecera}>
        <h2 id={id} className={estilos.titulo}>
          {titulo}
        </h2>
        {accion}
      </header>
      {children}
    </section>
  );
}

/** "Ver todo →" de un módulo que aún no existe: atenuado y sin enlace. */
export function EnlacePendiente({ texto }: { texto: string }) {
  return (
    <span className={estilos.enlacePendiente} title="Próximamente" aria-disabled="true">
      {texto} →
    </span>
  );
}

/** "Ver todos →" que lleva a la pantalla del módulo. */
export function EnlaceBloque({ texto, ruta }: { texto: string; ruta: string }) {
  return (
    <Link className={estilos.enlace} to={ruta}>
      {texto} →
    </Link>
  );
}
