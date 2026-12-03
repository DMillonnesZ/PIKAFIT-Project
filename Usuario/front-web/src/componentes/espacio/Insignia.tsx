import estilos from "./Insignia.module.css";

/** Número de no leídos sobre un ícono (desde 10 dice "9+"); con 0 no se muestra. */
export function Insignia({ cantidad }: { cantidad: number }) {
  if (cantidad <= 0) return null;
  return (
    <span key={cantidad} className={estilos.insignia} aria-label={`${cantidad} sin leer`}>
      {cantidad > 9 ? "9+" : cantidad}
    </span>
  );
}
