import { IconoPesa } from "@/componentes/ui/Iconos";
import type { Medio } from "@/tipos/rutinas";
import estilos from "./MedioEjercicio.module.css";

const ETIQUETAS: Record<Medio["tipo"], string> = { foto: "FOTO", gif: "GIF", video: "VIDEO" };

interface Props {
  medio: Medio | null;
  /** Texto alternativo: el nombre del ejercicio o de la rutina. */
  nombre: string;
  /** Muestra arriba a la izquierda si es foto, GIF o video. */
  conEtiqueta?: boolean;
  tamanoIcono?: number;
}

/** Foto o GIF como imagen, o video en bucle y sin sonido (se ven igual); sin medio, el icono de pesa. */
export function MedioEjercicio({ medio, nombre, conEtiqueta = false, tamanoIcono = 36 }: Props) {
  return (
    <span className={estilos.marco}>
      {medio === null ? (
        <span className={`${estilos.medio} ${estilos.vacio}`} aria-hidden="true">
          <IconoPesa tamano={tamanoIcono} />
        </span>
      ) : medio.tipo !== "video" ? (
        <img className={estilos.medio} src={medio.url} alt={nombre} loading="lazy" />
      ) : (
        <video
          className={estilos.medio}
          src={medio.url}
          aria-label={nombre}
          autoPlay
          loop
          muted
          playsInline
        />
      )}
      {conEtiqueta && medio && <span className={estilos.etiqueta}>{ETIQUETAS[medio.tipo]}</span>}
    </span>
  );
}
