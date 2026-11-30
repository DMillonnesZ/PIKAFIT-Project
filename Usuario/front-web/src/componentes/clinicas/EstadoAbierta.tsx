import estilos from "./EstadoAbierta.module.css";

/** Insignia "Abierto" (verde) o "Cerrado" (gris) según el horario de hoy. */
export function EstadoAbierta({ abierta }: { abierta: boolean }) {
  return (
    <span className={`${estilos.insignia} ${abierta ? estilos.abierta : estilos.cerrada}`}>
      <span className={estilos.punto} aria-hidden="true" />
      {abierta ? "Abierto" : "Cerrado"}
    </span>
  );
}
