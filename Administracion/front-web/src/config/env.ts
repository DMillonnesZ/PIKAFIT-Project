const apiUrl = import.meta.env.VITE_API_URL;

if (!apiUrl) {
  throw new Error("Falta VITE_API_URL: el frontend se construyó sin la URL de su API");
}

export const API_URL: string = apiUrl;

/**
 * Google Maps (mapa de las sedes). Es opcional: sin clave el panel funciona y el mapa muestra
 * "Falta configurar el mapa". Es una clave de navegador: la protegen sus restricciones en Google Cloud.
 */
const claveMapas: unknown = import.meta.env.VITE_GOOGLE_MAPS_API_KEY;
export const GOOGLE_MAPS_API_KEY: string | null = typeof claveMapas === "string" && claveMapas.trim() ? claveMapas.trim() : null;

/** Map ID de Google (lo piden los marcadores). Sin él se usa el de demostración de Google, válido para desarrollo. */
const idMapa: unknown = import.meta.env.VITE_GOOGLE_MAPS_MAP_ID;
export const GOOGLE_MAPS_MAP_ID: string = typeof idMapa === "string" && idMapa.trim() ? idMapa.trim() : "DEMO_MAP_ID";
