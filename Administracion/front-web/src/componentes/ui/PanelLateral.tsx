import { useEffect, useId, useRef, type ReactNode } from "react";
import { IconoCerrar } from "./Iconos";
import estilos from "./PanelLateral.module.css";

interface Props {
  titulo: string;
  descripcion?: ReactNode;
  /** Mientras guarda no se puede cerrar (Esc, fondo ni la X). */
  bloqueado?: boolean;
  onCerrar: () => void;
  /** Botones fijos abajo (Cancelar, Guardar…). */
  pie?: ReactNode;
  children: ReactNode;
}

/**
 * Panel que entra por la derecha sobre la pantalla (formularios largos y detalles), con el <dialog> nativo:
 * atrapa el foco, se cierra con Esc, con la X o al pulsar fuera y devuelve el foco al botón que lo abrió.
 * El padre lo monta para abrirlo y lo desmonta para cerrarlo.
 */
export function PanelLateral({ titulo, descripcion, bloqueado = false, onCerrar, pie, children }: Props) {
  const ref = useRef<HTMLDialogElement>(null);
  const id = useId();

  useEffect(() => {
    const panel = ref.current;
    if (panel && !panel.open) panel.showModal();
    return () => panel?.close();
  }, []);

  return (
    <dialog
      ref={ref}
      className={estilos.panel}
      aria-labelledby={`${id}-titulo`}
      onCancel={(evento) => {
        evento.preventDefault();
        if (!bloqueado) onCerrar();
      }}
      onClick={(evento) => {
        if (evento.target === evento.currentTarget && !bloqueado) onCerrar();
      }}
    >
      <div className={estilos.caja}>
        <header className={estilos.cabecera}>
          <div className={estilos.textos}>
            <h2 id={`${id}-titulo`} className={estilos.titulo}>
              {titulo}
            </h2>
            {descripcion && <p className={estilos.descripcion}>{descripcion}</p>}
          </div>
          <button
            type="button"
            className={estilos.cerrar}
            onClick={onCerrar}
            disabled={bloqueado}
            aria-label="Cerrar"
          >
            <IconoCerrar />
          </button>
        </header>
        <div className={estilos.cuerpo}>{children}</div>
        {pie && <footer className={estilos.pie}>{pie}</footer>}
      </div>
    </dialog>
  );
}
