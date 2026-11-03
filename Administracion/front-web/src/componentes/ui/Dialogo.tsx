import { useEffect, useId, useRef, type ReactNode } from "react";
import estilos from "./Dialogo.module.css";

interface Props {
  titulo: string;
  descripcion?: ReactNode;
  /** Mientras guarda no se puede cerrar con Esc ni con el fondo. */
  bloqueado?: boolean;
  onCerrar: () => void;
  children: ReactNode;
}

/**
 * Ventana modal sobre el panel con el <dialog> nativo: atrapa el foco, se cierra con Esc o al pulsar fuera
 * y devuelve el foco al botón que la abrió. El padre la monta para abrirla y la desmonta para cerrarla.
 */
export function Dialogo({ titulo, descripcion, bloqueado = false, onCerrar, children }: Props) {
  const ref = useRef<HTMLDialogElement>(null);
  const id = useId();

  useEffect(() => {
    const dialogo = ref.current;
    if (dialogo && !dialogo.open) dialogo.showModal();
    return () => dialogo?.close();
  }, []);

  return (
    <dialog
      ref={ref}
      className={estilos.dialogo}
      aria-labelledby={`${id}-titulo`}
      // Esc: el navegador dispara "cancel"; se cierra desde el padre para que React controle el estado
      onCancel={(evento) => {
        evento.preventDefault();
        if (!bloqueado) onCerrar();
      }}
      // Clic en el fondo oscuro (fuera de la tarjeta)
      onClick={(evento) => {
        if (evento.target === evento.currentTarget && !bloqueado) onCerrar();
      }}
    >
      <div className={estilos.contenido}>
        <header className={estilos.cabecera}>
          <h2 id={`${id}-titulo`} className={estilos.titulo}>
            {titulo}
          </h2>
          {descripcion && <p className={estilos.descripcion}>{descripcion}</p>}
        </header>
        {children}
      </div>
    </dialog>
  );
}
