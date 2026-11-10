import type { EstadoMaquina } from "@/tipos/maquinas";
import estilos from "./InsigniaMaquina.module.css";

/** Píldora del estado: verde operativa, ámbar en mantenimiento y roja fuera de servicio. El texto lo da el back. */
export function InsigniaMaquina({ estado, texto }: { estado: EstadoMaquina; texto: string }) {
  return (
    <span className={`${estilos.insignia} ${estilos[estado]}`}>
      <span className={estilos.punto} aria-hidden="true" />
      {texto}
    </span>
  );
}
