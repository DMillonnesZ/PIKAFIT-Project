const apiUrl = import.meta.env.VITE_API_URL;

if (!apiUrl) {
  throw new Error("Falta VITE_API_URL: el frontend se construyó sin la URL de su API");
}

export const API_URL: string = apiUrl;

/**
 * ID de cliente web de Google para "Continuar con Google". Es opcional: sin él el botón no aparece. Es público (va
 * en el navegador); el back acepta solo los IDs de GOOGLE_CLIENT_IDS.
 */
const idGoogle: unknown = import.meta.env.VITE_GOOGLE_CLIENT_ID;
export const GOOGLE_CLIENT_ID: string | null = typeof idGoogle === "string" && idGoogle.trim() ? idGoogle.trim() : null;

/**
 * Llave de CARTO para el mapa oscuro de "Cómo llegar" (gratis en carto.com/basemaps/apikey). Es pública: va en las
 * URL del mapa. Sin ella se usa el mapa de OpenStreetMap, oscurecido para que combine.
 */
const llaveMapa: unknown = import.meta.env.VITE_MAPA_LLAVE;
export const MAPA_LLAVE: string | null = typeof llaveMapa === "string" && llaveMapa.trim() ? llaveMapa.trim() : null;
