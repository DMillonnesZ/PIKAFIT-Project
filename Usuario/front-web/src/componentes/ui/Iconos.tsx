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
