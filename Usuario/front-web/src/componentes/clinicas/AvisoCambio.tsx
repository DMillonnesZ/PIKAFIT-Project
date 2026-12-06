import { useEffect, useRef } from "react";
import { createPortal } from "react-dom";
import { IconoRuta } from "@/componentes/ui/Iconos";
import estilos from "./AvisoCambio.module.css";

interface Props {
  /** Clínica donde ya tiene la atención pedida. */
  desde: string;
  /** Clínica a la que se quiere cambiar. */
  hacia: string;
  onConfirmar: () => void;
  onCerrar: () => void;
}

/** Insignia que salta al pedir la atención en otra clínica: se cancela la anterior y se pide en la nueva. */
export function AvisoCambio({ desde, hacia, onConfirmar, onCerrar }: Props) {
  const confirmar = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    confirmar.current?.focus();
    const alPresionar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") onCerrar();
    };
    document.addEventListener("keydown", alPresionar);
    return () => document.removeEventListener("keydown", alPresionar);
  }, [onCerrar]);

  return createPortal(
    <div className={estilos.capa} onClick={onCerrar}>
      <div
        className={estilos.insignia}
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="aviso-cambio-titulo"
        aria-describedby="aviso-cambio-texto"
        onClick={(evento) => evento.stopPropagation()}
      >
        <span className={estilos.icono} aria-hidden="true">
          <IconoRuta tamano={22} />
        </span>
        <div className={estilos.textos}>
          <strong id="aviso-cambio-titulo">¿Cambiar de clínica?</strong>
          <p id="aviso-cambio-texto">
            Se cancelará tu atención en <b>{desde}</b> y se pedirá en <b>{hacia}</b>.
          </p>
          <div className={estilos.botones}>
            <button type="button" className={estilos.no} onClick={onCerrar}>
              No, mantener
            </button>
            <button ref={confirmar} type="button" className={estilos.si} onClick={onConfirmar}>
              Sí, cambiar
            </button>
          </div>
        </div>
      </div>
    </div>,
    document.body,
  );
}
