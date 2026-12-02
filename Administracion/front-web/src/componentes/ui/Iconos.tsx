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

// Panel de administración (24 × 24, trazo de 1.8)
const TRAZO = { fill: "none", stroke: "currentColor", strokeWidth: 1.8, strokeLinecap: "round", strokeLinejoin: "round" } as const;

export function IconoInicio({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="3.5" width="7" height="7" rx="1.5" {...TRAZO} />
      <rect x="13.5" y="3.5" width="7" height="7" rx="1.5" {...TRAZO} />
      <rect x="3.5" y="13.5" width="7" height="7" rx="1.5" {...TRAZO} />
      <rect x="13.5" y="13.5" width="7" height="7" rx="1.5" {...TRAZO} />
    </svg>
  );
}

export function IconoConfiguracion({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="3" {...TRAZO} />
      <path
        d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.68 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.68a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"
        {...TRAZO}
      />
    </svg>
  );
}

export function IconoSalir({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M18.36 6.64a9 9 0 1 1-12.73 0M12 3v9" {...TRAZO} />
    </svg>
  );
}

export function IconoMenu({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 7h16M4 12h16M4 17h16" {...TRAZO} />
    </svg>
  );
}

export function IconoChevronIzquierda({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="m14.5 6-6 6 6 6" {...TRAZO} strokeWidth={2} />
    </svg>
  );
}

export function IconoChevronDerecha({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="m9.5 6 6 6-6 6" {...TRAZO} strokeWidth={2} />
    </svg>
  );
}

export function IconoUsuarios({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="9" cy="8" r="3.5" {...TRAZO} />
      <path d="M2.5 20c.6-3.6 3.2-5.5 6.5-5.5s5.9 1.9 6.5 5.5" {...TRAZO} />
      <path d="M15.5 4.8a3.3 3.3 0 0 1 0 6.4M18 14.8c2 .7 3.2 2.4 3.5 5.2" {...TRAZO} />
    </svg>
  );
}

export function IconoPesa({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M8 12h8M6 7.5v9M18 7.5v9M3.5 9.5v5M20.5 9.5v5" {...TRAZO} />
    </svg>
  );
}

export function IconoReportes({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="4" y="12" width="4" height="8" rx="1" {...TRAZO} />
      <rect x="10" y="7" width="4" height="13" rx="1" {...TRAZO} />
      <rect x="16" y="10" width="4" height="10" rx="1" {...TRAZO} />
    </svg>
  );
}

export function IconoPersonal({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3" y="5" width="18" height="14" rx="2" {...TRAZO} />
      <circle cx="8.5" cy="10.5" r="2" {...TRAZO} />
      <path d="M5.5 16c.5-1.6 1.6-2.4 3-2.4s2.5.8 3 2.4M14 10h4M14 13.5h3" {...TRAZO} />
    </svg>
  );
}

export function IconoPlanes({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path
        d="M3.5 11.4V5A1.5 1.5 0 0 1 5 3.5h6.4a1.5 1.5 0 0 1 1.06.44l7.6 7.6a1.5 1.5 0 0 1 0 2.12l-6.4 6.4a1.5 1.5 0 0 1-2.12 0l-7.6-7.6a1.5 1.5 0 0 1-.44-1.06z"
        {...TRAZO}
      />
      <circle cx="8" cy="8" r="1.4" {...TRAZO} />
    </svg>
  );
}

export function IconoSedes({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="5" y="3.5" width="14" height="17" rx="1.5" {...TRAZO} />
      <path d="M9 8h1M14 8h1M9 12h1M14 12h1M10.5 20.5V17h3v3.5" {...TRAZO} />
    </svg>
  );
}

export function IconoClinicas({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="3.5" width="17" height="17" rx="3" {...TRAZO} />
      <path d="M12 8v8M8 12h8" {...TRAZO} />
    </svg>
  );
}

export function IconoComunicados({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 10v4a1 1 0 0 0 1 1h2l5 4V5L7 9H5a1 1 0 0 0-1 1zM16 9a4 4 0 0 1 0 6M18.5 6.5a7.5 7.5 0 0 1 0 11" {...TRAZO} />
    </svg>
  );
}

export function IconoPase({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="3.5" width="6" height="6" rx="1" {...TRAZO} />
      <rect x="14.5" y="3.5" width="6" height="6" rx="1" {...TRAZO} />
      <rect x="3.5" y="14.5" width="6" height="6" rx="1" {...TRAZO} />
      <path d="M14.5 14.5H17V17M20.5 14.5v.01M14.5 20.5h.01M17.5 20.5h3v-3" {...TRAZO} />
    </svg>
  );
}

// Configuración: un ícono por parámetro
export function IconoLlave({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="7.5" cy="15.5" r="4" {...TRAZO} />
      <path d="M10.5 12.5 20 3M16 7l3 3M13.5 9.5l2 2" {...TRAZO} />
    </svg>
  );
}

export function IconoReloj({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="8.5" {...TRAZO} />
      <path d="M12 7.5V12l3 2" {...TRAZO} />
    </svg>
  );
}

export function IconoCampana({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15zM10 20.5a2 2 0 0 0 4 0" {...TRAZO} />
    </svg>
  );
}

export function IconoUsuarioReloj({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="9" cy="7.5" r="3.5" {...TRAZO} />
      <path d="M3 20c.5-3.5 3-5.5 6-5.5 1.2 0 2.3.3 3.2.9" {...TRAZO} />
      <circle cx="17" cy="17" r="4" {...TRAZO} />
      <path d="M17 15v2l1.3 1" {...TRAZO} />
    </svg>
  );
}

export function IconoDocumento({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path
        d="M14 3.5H7A1.5 1.5 0 0 0 5.5 5v14A1.5 1.5 0 0 0 7 20.5h10a1.5 1.5 0 0 0 1.5-1.5V8zM14 3.5V8h4.5M9 13h6M9 16.5h4"
        {...TRAZO}
      />
    </svg>
  );
}

export function IconoSubir({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 15v3.5A1.5 1.5 0 0 0 5.5 20h13a1.5 1.5 0 0 0 1.5-1.5V15M12 4v11M7.5 8.5 12 4l4.5 4.5" {...TRAZO} />
    </svg>
  );
}

export function IconoUbicacion({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 21s-6.5-5.6-6.5-11a6.5 6.5 0 0 1 13 0c0 5.4-6.5 11-6.5 11z" {...TRAZO} />
      <circle cx="12" cy="10" r="2.5" {...TRAZO} />
    </svg>
  );
}

export function IconoBateria({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="2.5" y="7.5" width="16" height="9" rx="2" {...TRAZO} />
      <path d="M21.5 10.5v3M6 10.5v3" {...TRAZO} />
    </svg>
  );
}

export function IconoLuna({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M20 14.5A8 8 0 1 1 9.5 4 6.5 6.5 0 0 0 20 14.5z" {...TRAZO} />
    </svg>
  );
}

export function IconoTendenciaSube({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M3.5 17l6-6 4 4 7-7M15 8h5.5v5.5" {...TRAZO} />
    </svg>
  );
}

export function IconoTendenciaBaja({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M3.5 7l6 6 4-4 7 7M15 16h5.5v-5.5" {...TRAZO} />
    </svg>
  );
}

export function IconoCalendarioCheck({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="5" width="17" height="15.5" rx="2.5" {...TRAZO} />
      <path d="M3.5 10h17M8 3v4M16 3v4M9 15l2 2 4-4" {...TRAZO} />
    </svg>
  );
}

export function IconoCheck({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="m5 12.5 4.5 4.5L19 7.5" {...TRAZO} strokeWidth={2.6} />
    </svg>
  );
}

// Inicio
export function IconoRayo({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M13.5 2.5 4.5 14h7l-1 7.5 9-11.5h-7z" fill="currentColor" stroke="currentColor" strokeWidth={1.2} strokeLinejoin="round" />
    </svg>
  );
}

export function IconoHerramienta({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path
        d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94z"
        {...TRAZO}
      />
    </svg>
  );
}

export function IconoFlechaDerecha({ tamano = 16 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M5 12h14M13 6l6 6-6 6" {...TRAZO} strokeWidth={2} />
    </svg>
  );
}

// Personal
export function IconoEscudo({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 3 4.5 6v5.5c0 4.6 3.1 8.2 7.5 9.5 4.4-1.3 7.5-4.9 7.5-9.5V6z" {...TRAZO} />
      <path d="m9 12 2 2 4-4" {...TRAZO} />
    </svg>
  );
}

export function IconoMaletin({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="7" width="17" height="12.5" rx="2" {...TRAZO} />
      <path d="M9 7V5.5A1.5 1.5 0 0 1 10.5 4h3A1.5 1.5 0 0 1 15 5.5V7M3.5 12.5h17" {...TRAZO} />
    </svg>
  );
}

export function IconoMas({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M12 5v14M5 12h14" {...TRAZO} strokeWidth={2.4} />
    </svg>
  );
}

export function IconoBuscar({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="11" cy="11" r="6.5" {...TRAZO} />
      <path d="m16 16 4 4" {...TRAZO} />
    </svg>
  );
}

export function IconoFiltro({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 7h9M17 7h3M4 17h3M11 17h9" {...TRAZO} />
      <circle cx="15" cy="7" r="2" {...TRAZO} />
      <circle cx="9" cy="17" r="2" {...TRAZO} />
    </svg>
  );
}

export function IconoTacho({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 7h16M9.5 7V4.5h5V7M6.5 7l.8 12a1.5 1.5 0 0 0 1.5 1.4h6.4a1.5 1.5 0 0 0 1.5-1.4l.8-12M10 11v6M14 11v6" {...TRAZO} />
    </svg>
  );
}

export function IconoPuntos({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="5.5" r="1.6" fill="currentColor" />
      <circle cx="12" cy="12" r="1.6" fill="currentColor" />
      <circle cx="12" cy="18.5" r="1.6" fill="currentColor" />
    </svg>
  );
}

export function IconoCerrar({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M6 6l12 12M18 6 6 18" {...TRAZO} strokeWidth={2.2} />
    </svg>
  );
}

export function IconoTelefono({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path
        d="M6.6 3.5h2.6l1.4 4.1-2 1.4a12 12 0 0 0 6.4 6.4l1.4-2 4.1 1.4v2.6a2 2 0 0 1-2.2 2A16.5 16.5 0 0 1 4.6 5.7a2 2 0 0 1 2-2.2z"
        {...TRAZO}
      />
    </svg>
  );
}

export function IconoImagen({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="4.5" width="17" height="15" rx="2" {...TRAZO} />
      <circle cx="9" cy="9.5" r="1.6" {...TRAZO} />
      <path d="m4 17 4.5-4.5 3.5 3.5 3-3 5 5" {...TRAZO} />
    </svg>
  );
}

export function IconoEditar({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 20h4L19 9l-4-4L4 16v4zM13.5 6.5l4 4" {...TRAZO} />
    </svg>
  );
}

export function IconoUsuarioMas({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="10" cy="8" r="3.5" {...TRAZO} />
      <path d="M3.5 20c.6-3.6 3.2-5.5 6.5-5.5 1.6 0 3 .4 4.1 1.2" {...TRAZO} />
      <path d="M19 13v6M16 16h6" {...TRAZO} />
    </svg>
  );
}

export function IconoBillete({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="2.5" y="6" width="19" height="12" rx="2" {...TRAZO} />
      <circle cx="12" cy="12" r="2.5" {...TRAZO} />
      <path d="M6 9.5v5M18 9.5v5" {...TRAZO} />
    </svg>
  );
}

export function IconoRenovar({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M20 11a8 8 0 0 0-14.3-4.9L4 8" {...TRAZO} />
      <path d="M4 4v4h4" {...TRAZO} />
      <path d="M4 13a8 8 0 0 0 14.3 4.9L20 16" {...TRAZO} />
      <path d="M20 20v-4h-4" {...TRAZO} />
    </svg>
  );
}

export function IconoUsuarioMenos({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="10" cy="8" r="3.5" {...TRAZO} />
      <path d="M3.5 20c.6-3.6 3.2-5.5 6.5-5.5 1.6 0 3 .4 4.1 1.2" {...TRAZO} />
      <path d="M16 16h6" {...TRAZO} />
    </svg>
  );
}

export function IconoProhibido({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <circle cx="12" cy="12" r="8.5" {...TRAZO} />
      <path d="M6 6l12 12" {...TRAZO} />
    </svg>
  );
}

export function IconoQr({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="3.5" width="6.5" height="6.5" rx="1" {...TRAZO} />
      <rect x="14" y="3.5" width="6.5" height="6.5" rx="1" {...TRAZO} />
      <rect x="3.5" y="14" width="6.5" height="6.5" rx="1" {...TRAZO} />
      <path d="M14 14h2.5v2.5H14zM18 18h2.5v2.5H18zM14 20.5h1M20.5 14v1.5" {...TRAZO} />
    </svg>
  );
}

export function IconoEtiqueta({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M3.5 12.6V4.5a1 1 0 0 1 1-1h8.1l7.9 7.9a1.4 1.4 0 0 1 0 2l-6.1 6.1a1.4 1.4 0 0 1-2 0z" {...TRAZO} />
      <circle cx="8.3" cy="8.3" r="1.4" {...TRAZO} />
    </svg>
  );
}

export function IconoMensaje({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M5 4.5h14a1.5 1.5 0 0 1 1.5 1.5v9a1.5 1.5 0 0 1-1.5 1.5h-7.5L7 20v-3.5H5A1.5 1.5 0 0 1 3.5 15V6A1.5 1.5 0 0 1 5 4.5z" {...TRAZO} />
      <path d="M8 9h8M8 12.5h5" {...TRAZO} />
    </svg>
  );
}

export function IconoDescargar({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M4 15v3.5A1.5 1.5 0 0 0 5.5 20h13a1.5 1.5 0 0 0 1.5-1.5V15M12 4v11M7.5 10.5 12 15l4.5-4.5" {...TRAZO} />
    </svg>
  );
}

// Asistencias
export function IconoEscanear({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M3.5 8V5a1.5 1.5 0 0 1 1.5-1.5h3M16 3.5h3A1.5 1.5 0 0 1 20.5 5v3M20.5 16v3a1.5 1.5 0 0 1-1.5 1.5h-3M8 20.5H5A1.5 1.5 0 0 1 3.5 19v-3M3.5 12h17" {...TRAZO} />
    </svg>
  );
}

export function IconoTeclado({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="2.5" y="5.5" width="19" height="13" rx="2" {...TRAZO} />
      <path d="M6 9.5h.01M9.3 9.5h.01M12.6 9.5h.01M15.9 9.5h.01M18 9.5h.01M6 12.5h.01M9.3 12.5h.01M12.6 12.5h.01M15.9 12.5h.01M18 12.5h.01M8 15.5h8" {...TRAZO} strokeWidth={2} />
    </svg>
  );
}

export function IconoLinterna({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M7.5 3.5h9v3l-2.5 4v10h-4v-10l-2.5-4zM7.5 6.5h9M12 13.5v2" {...TRAZO} />
    </svg>
  );
}

export function IconoLista({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M9 6.5h11M9 12h11M9 17.5h11M4.5 6.5h.01M4.5 12h.01M4.5 17.5h.01" {...TRAZO} strokeWidth={2} />
    </svg>
  );
}

/** Hoja de cálculo (descargas en Excel): una cuadrícula con su fila de encabezado. */
export function IconoHojaCalculo({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="4.5" width="17" height="15" rx="2" {...TRAZO} />
      <path d="M3.5 9.5h17M3.5 14.5h17M9.5 9.5v10" {...TRAZO} />
    </svg>
  );
}

/** Documento para imprimir (descargas en PDF): hoja con la esquina doblada y una franja de etiqueta. */
export function IconoArchivoPdf({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M14 3.5H7A1.5 1.5 0 0 0 5.5 5v14A1.5 1.5 0 0 0 7 20.5h10a1.5 1.5 0 0 0 1.5-1.5V8zM14 3.5V8h4.5" {...TRAZO} />
      <rect x="3.5" y="12" width="12" height="5" rx="1.2" fill="currentColor" />
    </svg>
  );
}

/** Catálogo de rutinas: tarjetas en cuadrícula, una con su marcador. */
export function IconoCatalogo({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <rect x="3.5" y="3.5" width="7" height="7" rx="1.5" {...TRAZO} />
      <rect x="13.5" y="3.5" width="7" height="7" rx="1.5" {...TRAZO} />
      <rect x="3.5" y="13.5" width="7" height="7" rx="1.5" {...TRAZO} />
      <path d="M14.5 13.5h5v7l-2.5-1.8-2.5 1.8z" {...TRAZO} />
    </svg>
  );
}

/** Inteligencia artificial: destello de cuatro puntas con uno chico. */
export function IconoIa({ tamano = 22 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M10 3.5c.6 3.6 2.4 5.4 6 6-3.6.6-5.4 2.4-6 6-.6-3.6-2.4-5.4-6-6 3.6-.6 5.4-2.4 6-6z" {...TRAZO} />
      <path d="M18 14.5c.3 1.6 1 2.3 2.5 2.5-1.5.3-2.2 1-2.5 2.5-.3-1.5-1-2.2-2.5-2.5 1.5-.2 2.2-.9 2.5-2.5z" {...TRAZO} />
    </svg>
  );
}

/** Mis rutinas: marcador. */
export function IconoMarcador({ tamano = 18 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path d="M7 3.5h10a1 1 0 0 1 1 1v16l-6-4-6 4v-16a1 1 0 0 1 1-1z" {...TRAZO} />
    </svg>
  );
}

/** Rutina destacada por la gerencia general. */
export function IconoEstrella({ tamano = 16 }: PropsIcono) {
  return (
    <svg width={tamano} height={tamano} viewBox="0 0 24 24" aria-hidden="true">
      <path
        d="m12 3.5 2.6 5.3 5.9.9-4.3 4.1 1 5.8-5.2-2.7-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z"
        {...TRAZO}
        fill="currentColor"
      />
    </svg>
  );
}
