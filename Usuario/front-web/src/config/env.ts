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
 * Llave de Google Maps (Maps JavaScript API) para el mapa de "Cómo llegar": la misma del mapa de sedes del panel. Es
 * pública: va en el navegador, por eso en Google Cloud se limita a las URL de las webs. Sin ella: OpenStreetMap.
 */
const llaveGoogleMapas: unknown = import.meta.env.VITE_GOOGLE_MAPS_API_KEY;
export const GOOGLE_MAPAS_LLAVE: string | null =
  typeof llaveGoogleMapas === "string" && llaveGoogleMapas.trim() ? llaveGoogleMapas.trim() : null;

/** ID de mapa de Google (Map ID), el mismo del panel. Opcional: sin él se usa el de demostración de Google. */
const idMapa: unknown = import.meta.env.VITE_GOOGLE_MAPS_MAP_ID;
export const GOOGLE_MAPA_ID: string = typeof idMapa === "string" && idMapa.trim() ? idMapa.trim() : "DEMO_MAP_ID";
