import estilos from "./PantallaCarga.module.css";

interface Props {
  mensaje?: string;
}

export function PantallaCarga({ mensaje = "Cargando…" }: Props) {
  return (
    <div className={estilos.pantalla} role="status" aria-live="polite">
      <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" />
      <span className={estilos.mensaje}>{mensaje}</span>
    </div>
  );
}