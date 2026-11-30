import { useState } from "react";
import { IconoUbicacion } from "@/componentes/ui/Iconos";
import estilos from "./FotoClinica.module.css";

interface Props {
  url?: string;
  /** Texto alternativo: el nombre de la clínica. */
  nombre: string;
}

/** Foto de la clínica que sube el panel. Si no tiene o no carga, un fondo con el ícono de ubicación. */
export function FotoClinica({ url, nombre }: Props) {
  const [fallo, setFallo] = useState(false);

  if (!url || fallo) {
    return (
      <div className={`${estilos.foto} ${estilos.vacia}`} role="img" aria-label={nombre}>
        <IconoUbicacion tamano={36} />
      </div>
    );
  }
  return (
    <img
      className={estilos.foto}
      src={url}
      alt={nombre}
      loading="lazy"
      decoding="async"
      onError={() => setFallo(true)}
    />
  );
}
