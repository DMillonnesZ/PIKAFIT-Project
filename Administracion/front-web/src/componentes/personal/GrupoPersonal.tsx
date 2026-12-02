import type { CSSProperties, ComponentType, ReactNode } from "react";
import type { PropsIcono } from "@/componentes/ui/Iconos";
import estilos from "./GrupoPersonal.module.css";

interface Props {
  titulo: string;
  Icono: ComponentType<PropsIcono>;
  cantidad: number;
  vacio: string;
  retraso?: number;
  /** Debajo de la lista: los números de página cuando el rol tiene muchas cuentas. */
  pie?: ReactNode;
  children: ReactNode;
}

/** Tarjeta de un rol: ícono, título con su contador y la lista de cuentas (o el texto de vacío). */
export function GrupoPersonal({ titulo, Icono, cantidad, vacio, retraso = 0, pie, children }: Props) {
  return (
    <section
      className={`${estilos.grupo} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
      aria-label={titulo}
    >
      <header className={estilos.cabecera}>
        <span className={estilos.icono}>
          <Icono tamano={22} />
        </span>
        <h2 className={estilos.titulo}>{titulo}</h2>
        <span className={estilos.contador} aria-label={`${cantidad} cuentas`}>
          {cantidad}
        </span>
      </header>
      {cantidad === 0 ? <p className={estilos.vacio}>{vacio}</p> : <ul className={estilos.lista}>{children}</ul>}
      {pie && <footer className={estilos.pie}>{pie}</footer>}
    </section>
  );
}
