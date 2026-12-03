import type { ReactNode } from "react";

export interface PropsIcono {
  tamano?: number;
}

export function IconoCorreo({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 18 18" aria-hidden="true">
      <rect x="2" y="4" width="14" height="10" rx="2" fill="none" stroke="currentColor" strokeWidth="1.9" />
      <path d="m3 5 6 4.5L15 5" fill="none" stroke="currentColor" strokeWidth="1.9" strokeLinejoin="round" />
    </svg>
  );
}

export function IconoCandado({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 18 18" aria-hidden="true">
      <rect x="3" y="8" width="12" height="8" rx="2" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M6 8V5.8a3 3 0 0 1 6 0V8" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </svg>
  );
}

export function IconoOjo({ tamano = 20 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 20 20" aria-hidden="true">
      <path d="M2 10s3-5.5 8-5.5S18 10 18 10s-3 5.5-8 5.5S2 10 2 10z" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <circle cx="10" cy="10" r="2.5" fill="none" stroke="currentColor" strokeWidth="1.6" />
    </svg>
  );
}

export function IconoOjoTachado({ tamano = 20 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 20 20" aria-hidden="true">
      <path d="M2 10s3-5.5 8-5.5S18 10 18 10s-3 5.5-8 5.5S2 10 2 10z" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <circle cx="10" cy="10" r="2.5" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M3 3l14 14" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
    </svg>
  );
}

export function IconoFlechaAtras({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 18 18" aria-hidden="true">
      <path
        d="M15 9H4M8.5 4.5 4 9l4.5 4.5"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

export function IconoInfo({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 18 18" aria-hidden="true">
      <circle cx="9" cy="9" r="7" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <path d="M9 8v4.5M9 5.4v.1" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
    </svg>
  );
}

/** Íconos de trazo en una cuadrícula de 24: todos heredan el color del texto. */
function Trazo({ tamano, children }: { tamano: number; children: ReactNode }) {
  return (
    <svg
      width={tamano}
      height={tamano}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {children}
    </svg>
  );
}

export function IconoUbicacion({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M12 21s-7-6.2-7-11.5a7 7 0 0 1 14 0C19 14.8 12 21 12 21z" />
      <circle cx="12" cy="9.5" r="2.5" />
    </Trazo>
  );
}

export function IconoMapa({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M9 4 3.5 6.2v13.3L9 17.3l6 2.4 5.5-2.2V4.2L15 6.4 9 4z" />
      <path d="M9 4v13.3M15 6.4v13.3" />
    </Trazo>
  );
}

export function IconoAuto({ tamano = 20 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M5 16.5V12l1.8-4.6A2 2 0 0 1 8.7 6h6.6a2 2 0 0 1 1.9 1.4L19 12v4.5" />
      <path d="M3.5 16.5h17M5 12h14" />
      <circle cx="7.5" cy="16.5" r="1.8" />
      <circle cx="16.5" cy="16.5" r="1.8" />
    </Trazo>
  );
}

export function IconoBus({ tamano = 20 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="5" y="3" width="14" height="15" rx="2.5" />
      <path d="M5 11h14M8 21v-3M16 21v-3" />
      <circle cx="8.5" cy="14.5" r=".6" />
      <circle cx="15.5" cy="14.5" r=".6" />
    </Trazo>
  );
}

export function IconoCaminar({ tamano = 20 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <circle cx="13" cy="4" r="1.8" />
      <path d="m9.5 21 2.2-6.5L14 17v4M8 11l2.5-3.5h3L16 11l2.5 1M11.7 14.5 13.5 7.5" />
    </Trazo>
  );
}

export function IconoQr({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="3.5" y="3.5" width="6" height="6" rx="1" />
      <rect x="14.5" y="3.5" width="6" height="6" rx="1" />
      <rect x="3.5" y="14.5" width="6" height="6" rx="1" />
      <path d="M14.5 14.5h2.5v2.5M20.5 14.5v.01M14.5 20.5h.01M17.5 20.5h3v-3" />
    </Trazo>
  );
}

export function IconoChevron({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="m9 6 6 6-6 6" />
    </Trazo>
  );
}

/** Nube con la flecha hacia arriba: subir archivos. */
export function IconoNube({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M7 18.5h-.5a4.5 4.5 0 0 1-.6-8.96A6 6 0 0 1 17.6 8.1 4.75 4.75 0 0 1 17.5 18.5H17" />
      <path d="M12 20v-8M8.75 14.75 12 11.5l3.25 3.25" />
    </Trazo>
  );
}

export function IconoSubir({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M12 15V4M7.5 8.5 12 4l4.5 4.5" />
      <path d="M4 15v3.5A1.5 1.5 0 0 0 5.5 20h13a1.5 1.5 0 0 0 1.5-1.5V15" />
    </Trazo>
  );
}

export function IconoDocumento({ tamano = 20 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z" />
      <path d="M14 3v5h5M9 13h6M9 17h4" />
    </Trazo>
  );
}

export function IconoTelefono({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M5 4h3.5l1.5 4-2 1.5a11 11 0 0 0 6.5 6.5l1.5-2 4 1.5V19a1.5 1.5 0 0 1-1.6 1.5A16.5 16.5 0 0 1 3.5 5.6 1.5 1.5 0 0 1 5 4z" />
    </Trazo>
  );
}

export function IconoCalendario({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="3.5" y="5" width="17" height="15" rx="2" />
      <path d="M3.5 10h17M8 3v4M16 3v4M9 14.5l2 2 4-4" />
    </Trazo>
  );
}

/** Documento de identidad (DNI). */
export function IconoDni({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="2.5" y="5" width="19" height="14" rx="2" />
      <circle cx="8.5" cy="11" r="2" />
      <path d="M5.5 16c.6-1.4 1.7-2 3-2s2.4.6 3 2M14 10h4.5M14 13.5h3" />
    </Trazo>
  );
}

export function IconoReloj({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <circle cx="12" cy="12" r="8.5" />
      <path d="M12 7.5V12l3 2" />
    </Trazo>
  );
}

export function IconoRenovar({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M19.5 12a7.5 7.5 0 1 1-2.2-5.3" />
      <path d="M19.5 4.5v4h-4" />
    </Trazo>
  );
}

export function IconoEnlaceExterno({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M14 4h6v6M20 4l-9 9" />
      <path d="M18 14v4.5a1.5 1.5 0 0 1-1.5 1.5h-11A1.5 1.5 0 0 1 4 18.5v-11A1.5 1.5 0 0 1 5.5 6H10" />
    </Trazo>
  );
}

export function IconoCheck({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="m5 12.5 4.5 4.5L19 7.5" />
    </Trazo>
  );
}

/** Indicaciones de la ruta: el ícono que manda el back ("derecha", "ovalo"…). */
export function IconoIndicacion({ icono, tamano = 20 }: PropsIcono & { icono: string }) {
  switch (icono) {
    case "derecha":
      return (
        <Trazo tamano={tamano}>
          <path d="M7 20v-7a4 4 0 0 1 4-4h8M15 5l4 4-4 4" />
        </Trazo>
      );
    case "izquierda":
      return (
        <Trazo tamano={tamano}>
          <path d="M17 20v-7a4 4 0 0 0-4-4H5M9 5 5 9l4 4" />
        </Trazo>
      );
    case "vuelta":
      return (
        <Trazo tamano={tamano}>
          <path d="M8 20V9a4 4 0 0 1 8 0v4M12.5 10l3.5 3.5 3.5-3.5" />
        </Trazo>
      );
    case "ovalo":
      return (
        <Trazo tamano={tamano}>
          <circle cx="12" cy="11" r="4" />
          <path d="M12 21v-6M15 8l3.5-3.5M15.5 4.5h3v3" />
        </Trazo>
      );
    case "llegada":
      return <IconoUbicacion tamano={tamano} />;
    case "bus":
      return <IconoBus tamano={tamano} />;
    case "caminar":
      return <IconoCaminar tamano={tamano} />;
    case "salida":
      return (
        <Trazo tamano={tamano}>
          <circle cx="12" cy="12" r="3" />
          <path d="M12 3v3M12 18v3M3 12h3M18 12h3" />
        </Trazo>
      );
    default:
      return (
        <Trazo tamano={tamano}>
          <path d="M12 20V4M6 10l6-6 6 6" />
        </Trazo>
      );
  }
}

export function IconoRuta({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <circle cx="6" cy="18" r="2.5" />
      <circle cx="18" cy="6" r="2.5" />
      <path d="M8.5 18H15a3 3 0 0 0 0-6H9a3 3 0 0 1 0-6h6.5" />
    </Trazo>
  );
}

export function IconoApagar({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M12 3v8" />
      <path d="M7.05 6.05a7.5 7.5 0 1 0 9.9 0" />
    </Trazo>
  );
}

export function IconoBuscar({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <circle cx="11" cy="11" r="6.5" />
      <path d="m16 16 4 4" />
    </Trazo>
  );
}

/** Dos líneas con sus perillas: filtros. */
export function IconoFiltro({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M4 7h9M17 7h3M4 17h3M11 17h9" />
      <circle cx="15" cy="7" r="2" />
      <circle cx="9" cy="17" r="2" />
    </Trazo>
  );
}

export function IconoCerrar({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M6 6l12 12M18 6 6 18" />
    </Trazo>
  );
}

export function IconoLinterna({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M7.5 3.5h9v3l-2.5 4v10h-4v-10l-2.5-4zM7.5 6.5h9M12 13.5v2" />
    </Trazo>
  );
}

export function IconoCelular({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="6.5" y="2.5" width="11" height="19" rx="2.5" />
      <path d="M10.5 18.5h3" />
    </Trazo>
  );
}

/** Mancuerna: rutina. */
export function IconoPesa({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M6.5 6.5v11M17.5 6.5v11M3.5 9v6M20.5 9v6M6.5 12h11" />
    </Trazo>
  );
}

/** Globo de chat con un destello: Coach IA. */
export function IconoCoach({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M20.5 11.5a8 8 0 0 1-11.6 7.15L3.5 20l1.4-4.6A8 8 0 1 1 20.5 11.5z" />
      <path d="M12 7.5l.9 2.6 2.6.9-2.6.9-.9 2.6-.9-2.6-2.6-.9 2.6-.9z" />
    </Trazo>
  );
}

/** Persona: perfil. */
export function IconoUsuario({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <circle cx="12" cy="8" r="4" />
      <path d="M4.5 20.5a7.5 7.5 0 0 1 15 0" />
    </Trazo>
  );
}

/** Campana: comunicados. */
export function IconoCampana({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 2h-15z" />
      <path d="M10 21a2.2 2.2 0 0 0 4 0" />
    </Trazo>
  );
}

/** Micrófono: hablar por audio. */
export function IconoMicrofono({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="9" y="3" width="6" height="11" rx="3" />
      <path d="M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21" />
    </Trazo>
  );
}

/** Flecha hacia arriba: enviar el mensaje. */
export function IconoEnviar({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M12 19V5M6 11l6-6 6 6" />
    </Trazo>
  );
}

/** Clip: adjuntar fotos o PDF. */
export function IconoClip({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="m20 11.5-7.8 7.8a5 5 0 0 1-7.1-7.1l8.2-8.2a3.4 3.4 0 0 1 4.8 4.8l-8.2 8.2a1.7 1.7 0 0 1-2.4-2.4l7.5-7.5" />
    </Trazo>
  );
}

/** Parlante: escuchar la respuesta. */
export function IconoAltavoz({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M4 9.5h3.5L12 5.5v13l-4.5-4H4z" />
      <path d="M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11" />
    </Trazo>
  );
}

/** Más: abre las opciones del chat (adjuntar, nueva conversación). */
export function IconoMas({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M12 5v14M5 12h14" />
    </Trazo>
  );
}

/** Etiqueta de precio: promociones. */
export function IconoEtiqueta({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M3.5 12.6V4.5a1 1 0 0 1 1-1h8.1l8 8a1.5 1.5 0 0 1 0 2.1l-6.9 6.9a1.5 1.5 0 0 1-2.1 0z" />
      <circle cx="8.5" cy="8.5" r="1.5" />
    </Trazo>
  );
}

/** Llave inglesa: mantenimiento. */
export function IconoHerramienta({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M14.5 6.5a4 4 0 0 0 5 5l-8.8 8.8a2.1 2.1 0 0 1-3-3l8.8-8.8z" />
      <path d="M14.5 6.5a4 4 0 0 1 4.6-3.3l-2.6 2.6.6 2.5 2.5.6 2.6-2.6a4 4 0 0 1-3.3 4.6" />
    </Trazo>
  );
}

/** Cámara: cambiar la foto de perfil. */
export function IconoCamara({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M4 8.5A1.5 1.5 0 0 1 5.5 7h2.2l1.5-2h5.6l1.5 2h2.2A1.5 1.5 0 0 1 20 8.5v9a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5z" />
      <circle cx="12" cy="12.5" r="3.5" />
    </Trazo>
  );
}

/** Lápiz: editar. */
export function IconoLapiz({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M4 20h4L19 9a2.8 2.8 0 0 0-4-4L4 16v4Z" />
      <path d="m13.5 6.5 4 4" />
    </Trazo>
  );
}

/** Balanza: el peso. */
export function IconoBalanza({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M6.5 8h11l2.5 12H4L6.5 8Z" />
      <circle cx="12" cy="5.5" r="2.5" />
      <path d="m12 12-1.5 3" />
    </Trazo>
  );
}

/** Regla: la altura. */
export function IconoRegla({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <rect x="7" y="3" width="10" height="18" rx="1.5" />
      <path d="M7 7h3M7 11h4M7 15h3M7 19h2" />
    </Trazo>
  );
}

/** Escudo: alergias o restricciones. */
export function IconoEscudo({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M12 3.5 5 6v5.5c0 4.2 3 7.6 7 9 4-1.4 7-4.8 7-9V6l-7-2.5Z" />
    </Trazo>
  );
}

/** Diana: el objetivo. */
export function IconoDiana({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <circle cx="12" cy="12" r="8.5" />
      <circle cx="12" cy="12" r="4.5" />
      <circle cx="12" cy="12" r="1" />
    </Trazo>
  );
}

/** Salud: una cruz con el pulso, para los resultados médicos. */
export function IconoSalud({ tamano = 18 }: PropsIcono) {
  return (
    <Trazo tamano={tamano}>
      <path d="M9 3.5h6v5.5h5.5v6H15v5.5H9V15H3.5V9H9V3.5Z" />
      <path d="M6 12h3l1.5-2 2 4 1.5-2h4" />
    </Trazo>
  );
}
