import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { IconoCalendarioCheck, IconoCheck, IconoPase } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import type { ResumenRecepcion } from "@/tipos/recepcion";
import estilos from "./Inicio.module.css";

const SIN_DATOS = "No se pudo cargar. Inténtalo más tarde.";

/** Inicio del personal de una clínica afiliada: solicitudes pendientes y atenciones de hoy y de la semana. */
export function InicioClinica() {
  const [resumen, setResumen] = useState<ResumenRecepcion | null>(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    recepcionServicio
      .resumen({ signal: control.signal })
      .then(setResumen)
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setFallo(true);
      });
    return () => control.abort();
  }, []);

  const vacio = fallo ? SIN_DATOS : "Cargando…";
  return (
    <div className={estilos.cuadricula}>
      <div className={estilos.tercio}>
        <TarjetaIndicador
          titulo="Solicitudes pendientes"
          Icono={IconoPase}
          valor={resumen?.pendientes ?? null}
          detalle="Socios esperando su QR"
          vacio={vacio}
          retraso={60}
        />
      </div>
      <div className={estilos.tercio}>
        <TarjetaIndicador
          titulo="Atendidas hoy"
          Icono={IconoCheck}
          valor={resumen?.atendidas_hoy ?? null}
          vacio={vacio}
          retraso={120}
        />
      </div>
      <div className={estilos.tercio}>
        <TarjetaIndicador
          titulo="Atendidas en 7 días"
          Icono={IconoCalendarioCheck}
          valor={resumen?.atendidas_semana ?? null}
          vacio={vacio}
          retraso={180}
        />
      </div>
      <div className={estilos.completo}>
        <Link to={RUTAS.recepcion} className={estilos.irRecepcion}>
          Ir a Recepción para generar los QR →
        </Link>
      </div>
    </div>
  );
}
