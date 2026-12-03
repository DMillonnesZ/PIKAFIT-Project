import estilos from "./LogoArchivo.module.css";

export type TipoArchivo = "pdf" | "word" | "excel" | "imagen";

const ETIQUETAS: Record<TipoArchivo, string> = { pdf: "PDF", word: "DOC", excel: "XLS", imagen: "IMG" };

/** Logo del tipo de archivo: una hoja con la esquina doblada y una franja de color con PDF, DOC, XLS o IMG. */
export function LogoArchivo({ tipo, tamano = 24 }: { tipo: TipoArchivo; tamano?: number }) {
  return (
    <svg
      className={`${estilos.logo} ${estilos[tipo]}`}
      width={tamano}
      height={tamano}
      viewBox="0 0 24 24"
      role="img"
      aria-label={ETIQUETAS[tipo]}
    >
      <path className={estilos.hoja} d="M6 1.5h8.5l5 5V21a1.5 1.5 0 0 1-1.5 1.5H6A1.5 1.5 0 0 1 4.5 21V3A1.5 1.5 0 0 1 6 1.5Z" />
      <path className={estilos.doblez} d="M14.5 1.5v3.5a1.5 1.5 0 0 0 1.5 1.5h3.5" />
      <rect className={estilos.franja} x="1.5" y="11" width="16" height="7.5" rx="1.5" />
      <text className={estilos.texto} x="9.5" y="16.6" textAnchor="middle">
        {ETIQUETAS[tipo]}
      </text>
    </svg>
  );
}
