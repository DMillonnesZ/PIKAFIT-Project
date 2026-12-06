import { ESTADOS_SOCIO, TONOS_CUENTA_APP } from "@/constantes/socios";
import type { CuentaApp, EstadoSocio } from "@/tipos/socios";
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

/** Píldora de la cuenta del socio en PikaFit (Cuenta activada, Pendiente de activar, Código vencido…). */
export function InsigniaCuentaApp({ cuenta }: { cuenta: CuentaApp }) {
  return (
    <span className={`${estilos.insignia} ${estilos[TONOS_CUENTA_APP[cuenta.estado]]}`}>{cuenta.estado_texto}</span>
  );
}
