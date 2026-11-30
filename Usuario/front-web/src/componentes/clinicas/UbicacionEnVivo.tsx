import { IconoMira } from "@/componentes/ui/Iconos";
import { useUbicacion } from "@/hooks/useUbicacion";
import estilos from "./UbicacionEnVivo.module.css";

const TEXTOS = {
  buscando: "Buscando tu ubicación…",
  activa: "Ubicación en tiempo real",
  denegada: "Ubicación desactivada",
  no_disponible: "No pudimos obtener tu ubicación",
} as const;

/** Estado de la ubicación del socio. Si no está activa, explica cómo activarla y permite reintentar. */
export function UbicacionEnVivo() {
  const { estado, reintentar } = useUbicacion();

  return (
    <div className={`${estilos.caja} ${estilos[estado]}`} role="status">
      <span className={`${estilos.indicador} ${estado === "buscando" ? "anim-girar" : ""}`} aria-hidden="true">
        {estado === "activa" ? <span className={estilos.pulso} /> : <IconoMira tamano={16} />}
      </span>
      <span className={estilos.textos}>
        <strong>{TEXTOS[estado]}</strong>
        {estado === "denegada" && <small>Permítela en tu navegador para ver primero las más cercanas a ti.</small>}
      </span>
      {(estado === "denegada" || estado === "no_disponible") && (
        <button type="button" className={estilos.reintentar} onClick={reintentar}>
          Reintentar
        </button>
      )}
    </div>
  );
}
