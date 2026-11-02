import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { IconoCheck, IconoPase, IconoReloj } from "@/componentes/ui/Iconos";
import estilos from "./Inicio.module.css";

const VACIO_PASES = "Disponible cuando se active Pases médicos.";

/**
 * Inicio del personal de una clínica afiliada. No carga el resumen del gimnasio (son datos del gimnasio y el back
 * responde 403): por ahora muestra las tarjetas de pases médicos vacías; se llenan con la HU-011.
 */
export function InicioClinica() {
  return (
    <div className={estilos.cuadricula}>
      <div className={estilos.tercio}>
        <TarjetaIndicador titulo="Pases pendientes" Icono={IconoPase} valor={null} vacio={VACIO_PASES} retraso={60} />
      </div>
      <div className={estilos.tercio}>
        <TarjetaIndicador titulo="Aprobados hoy" Icono={IconoCheck} valor={null} vacio={VACIO_PASES} retraso={120} />
      </div>
      <div className={estilos.tercio}>
        <TarjetaIndicador titulo="Por vencer" Icono={IconoReloj} valor={null} vacio={VACIO_PASES} retraso={180} />
      </div>
    </div>
  );
}
