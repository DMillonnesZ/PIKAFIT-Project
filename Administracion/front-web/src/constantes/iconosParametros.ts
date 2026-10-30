import type { ComponentType } from "react";
import {
  IconoBateria,
  IconoCalendarioCheck,
  IconoCampana,
  IconoClinicas,
  IconoConfiguracion,
  IconoDocumento,
  IconoLlave,
  IconoLuna,
  IconoPase,
  IconoReloj,
  IconoSubir,
  IconoTendenciaBaja,
  IconoTendenciaSube,
  IconoUbicacion,
  IconoUsuarioReloj,
  type PropsIcono,
} from "@/componentes/ui/Iconos";

/** Ícono de cada parámetro en la pantalla de configuración (clave del back → ícono). */
const ICONOS: Record<string, ComponentType<PropsIcono>> = {
  intentos_inicio_sesion: IconoLlave,
  bloqueo_inicio_sesion_minutos: IconoReloj,
  dias_aviso_vencimiento_membresia: IconoCampana,
  socio_inactivo_dias: IconoUsuarioReloj,
  pase_medico_vigencia_minutos: IconoPase,
  resultados_medicos_vigencia_dias: IconoDocumento,
  archivo_tamano_maximo_mb: IconoSubir,
  clinicas_radio_busqueda_km: IconoUbicacion,
  clinicas_maximo_resultados: IconoClinicas,
  umbral_fatiga: IconoBateria,
  umbral_sueno_horas: IconoLuna,
  rpe_sobrecarga: IconoTendenciaSube,
  rpe_descarga: IconoTendenciaBaja,
  rpe_sesiones_minimas: IconoCalendarioCheck,
};

/** Si el back agrega un parámetro nuevo sin ícono aquí, se muestra el engranaje. */
export function iconoDeParametro(clave: string): ComponentType<PropsIcono> {
  return ICONOS[clave] ?? IconoConfiguracion;
}
