import { MAPA_LLAVE } from "@/config/env";

/**
 * Mapa base de "Cómo llegar". Con la llave de CARTO (VITE_MAPA_LLAVE): su estilo oscuro. Sin llave: las calles de
 * OpenStreetMap, que no piden llave, oscurecidas con un filtro para que combinen con la app. Los créditos son
 * obligatorios en ambos y se muestran en la esquina del mapa.
 */
const OSM = "&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap</a>";

export const MAPA_BASE = MAPA_LLAVE
  ? {
      teselas: `https://basemaps.cartocdn.com/rastertiles/dark_all/{z}/{x}/{y}.png?key=${encodeURIComponent(MAPA_LLAVE)}`,
      creditos: `${OSM} &copy; <a href="https://carto.com/attributions">CARTO</a>`,
      oscurecer: false,
    }
  : {
      teselas: "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
      creditos: OSM,
      oscurecer: true,
    };
