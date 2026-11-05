import { ESTADOS_SOCIO } from "@/constantes/socios";
import type { EstadoSocio } from "@/tipos/socios";
import estilos from "./InsigniaEstado.module.css";

/** Píldora del estado del socio (Activo, Por vencer, Vencido…). El detalle sale al pasar el cursor. */
export function InsigniaEstado({ estado, detalle }: { estado: EstadoSocio; detalle?: string }) {
  const { texto, tono } = ESTADOS_SOCIO[estado];
  return (
    <span className={`${estilos.insignia} ${estilos[tono]}`} title={detalle}>
      {texto}
    </span>
  );
}
