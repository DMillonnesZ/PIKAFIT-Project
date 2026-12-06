import { useEffect, useId, useRef } from "react";
import { Boton } from "@/componentes/ui/Boton";
import type { Aviso } from "@/layouts/avisoAcceso";
import estilos from "./AvisoRayo.module.css";

interface Props {
  aviso: Aviso;
  onActivar: (correo: string) => void;
  onCerrar: () => void;
}

const TEXTOS = {
  activar: {
    lineas: ["¡Activa", "tu cuenta!"],
    mensaje: "Usa el código que te enviamos al correo cuando te inscribiste en el gimnasio.",
  },
  "no-socio": {
    lineas: ["¿Aún no", "eres socio?"],
    mensaje:
      "Inscríbete en la recepción de cualquiera de nuestras sedes y te enviaremos tu código de activación.",
  },
} as const;

/**
 * Rayo amarillo con el aviso del acceso: entra con un golpe (crece, rebota y se asienta) y sus chispas destellan.
 * Debajo, una tarjeta con el mensaje y lo que se puede hacer. Escape lo cierra.
 */
export function AvisoRayo({ aviso, onActivar, onCerrar }: Props) {
  const id = useId();
  const principal = useRef<HTMLButtonElement>(null);
  const textos = TEXTOS[aviso.tipo];

  // El foco va al botón principal para que el teclado y los lectores de pantalla lleguen al aviso
  useEffect(() => {
    principal.current?.focus();
    const alPulsar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") onCerrar();
    };
    window.addEventListener("keydown", alPulsar);
    return () => window.removeEventListener("keydown", alPulsar);
  }, [aviso, onCerrar]);

  return (
    <div className={estilos.aviso} role="alertdialog" aria-labelledby={`${id}-titulo`} aria-describedby={`${id}-mensaje`}>
      <div className={estilos.rayo}>
        <span className={`${estilos.chispa} ${estilos.chispa1}`} aria-hidden="true" />
        <span className={`${estilos.chispa} ${estilos.chispa2}`} aria-hidden="true" />
        <span className={`${estilos.chispa} ${estilos.chispa3}`} aria-hidden="true" />
        <svg className={estilos.forma} viewBox="0 0 300 200" aria-hidden="true">
          <path d="M20 40 L294 6 L272 114 L178 124 L124 196 L138 132 L6 144 Z" />
        </svg>
        <p className={estilos.titulo} id={`${id}-titulo`}>
          <span>{textos.lineas[0]}</span>
          <span>{textos.lineas[1]}</span>
        </p>
      </div>

      <div className={estilos.tarjeta}>
        <p id={`${id}-mensaje`}>{textos.mensaje}</p>
        <div className={estilos.acciones}>
          {aviso.tipo === "activar" ? (
            <>
              <Boton ref={principal} onClick={() => onActivar(aviso.correo)}>
                Activar mi cuenta
              </Boton>
              <Boton variante="discreto" onClick={onCerrar}>
                Ahora no
              </Boton>
            </>
          ) : (
            <Boton ref={principal} onClick={onCerrar}>
              Entendido
            </Boton>
          )}
        </div>
      </div>
    </div>
  );
}
