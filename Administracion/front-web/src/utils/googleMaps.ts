/**
 * Carga de Google Maps JavaScript API (mapa de las sedes) bajo demanda: el script solo se descarga la primera vez
 * que se abre un mapa y se reutiliza en los siguientes. Solo se tipa lo que usa el panel.
 */

export interface Coordenadas {
  lat: number;
  lng: number;
}

/** LatLng de Google (con métodos) o un literal; según la versión, el marcador devuelve uno u otro. */
type PosicionGoogle = { lat: number | (() => number); lng: number | (() => number) };

interface Escucha {
  remove(): void;
}

export interface MapaGoogle {
  addListener(evento: "click", accion: (evento: { latLng: PosicionGoogle | null }) => void): Escucha;
  panTo(posicion: Coordenadas): void;
  setZoom(zoom: number): void;
}

/** El marcador es un elemento HTML: sus eventos van con addEventListener ("gmp-dragend"). */
export interface MarcadorGoogle extends HTMLElement {
  position: PosicionGoogle | null | undefined;
  map: MapaGoogle | null;
  gmpDraggable: boolean | null;
}

interface BibliotecasMapa {
  Map: new (contenedor: HTMLElement, opciones: Record<string, unknown>) => MapaGoogle;
  AdvancedMarkerElement: new (opciones: Record<string, unknown>) => MarcadorGoogle;
  /** Es un elemento HTML: se pasa directo como contenido del marcador. */
  PinElement: new (opciones: Record<string, unknown>) => HTMLElement;
}

declare global {
  interface Window {
    google?: { maps?: { importLibrary(nombre: string): Promise<unknown> } };
    /** Google la llama si la clave no es válida o no tiene permiso para este sitio. */
    gm_authFailure?: () => void;
    __pikafitMapasListos?: () => void;
  }
}

let carga: Promise<BibliotecasMapa> | null = null;
let claveRechazada = false;
const oyentesRechazo = new Set<() => void>();

/** Se ejecuta si Google rechaza la clave (también si ocurre después de cargar el mapa). Devuelve cómo dejar de oír. */
export function alRechazarClave(oyente: () => void): () => void {
  oyentesRechazo.add(oyente);
  return () => {
    oyentesRechazo.delete(oyente);
  };
}

export function claveFueRechazada(): boolean {
  return claveRechazada;
}

const ID_SCRIPT = "pikafit-google-maps";

function descargarScript(clave: string): Promise<void> {
  return new Promise((resolver, rechazar) => {
    // Ya cargado (ej. Vite recargó este módulo en desarrollo): no se vuelve a incluir el script
    if (window.google?.maps?.importLibrary) {
      resolver();
      return;
    }
    window.__pikafitMapasListos = () => resolver();
    if (document.getElementById(ID_SCRIPT)) return; // descargándose: avisa al terminar
    window.gm_authFailure = () => {
      claveRechazada = true;
      oyentesRechazo.forEach((oyente) => oyente());
    };
    const parametros = new URLSearchParams({
      key: clave,
      v: "weekly",
      loading: "async",
      callback: "__pikafitMapasListos",
      language: "es",
      region: "PE",
    });
    const script = document.createElement("script");
    script.id = ID_SCRIPT;
    script.src = `https://maps.googleapis.com/maps/api/js?${parametros.toString()}`;
    script.async = true;
    script.onerror = () => {
      script.remove();
      rechazar(new Error("No se pudo descargar Google Maps"));
    };
    document.head.append(script);
  });
}

let script: Promise<void> | null = null;

/** Descarga el script de Google una sola vez; sin internet, el siguiente intento lo vuelve a descargar. */
function asegurarScript(clave: string): Promise<void> {
  script ??= descargarScript(clave).catch((error: unknown) => {
    script = null;
    throw error;
  });
  return script;
}

/** Carga una biblioteca de Google Maps ("maps", "marker", "places", "geocoding"). */
async function importar<T>(clave: string, nombre: string): Promise<T> {
  await asegurarScript(clave);
  const maps = window.google?.maps;
  if (!maps) throw new Error("Google Maps no quedó disponible");
  return (await maps.importLibrary(nombre)) as T;
}

/** Clases del mapa y del marcador. */
export function cargarGoogleMaps(clave: string): Promise<BibliotecasMapa> {
  carga ??= Promise.all([
    importar<Pick<BibliotecasMapa, "Map">>(clave, "maps"),
    importar<Omit<BibliotecasMapa, "Map">>(clave, "marker"),
  ])
    .then(([bibliotecaMapa, bibliotecaMarcador]) => ({ ...bibliotecaMapa, ...bibliotecaMarcador }))
    .catch((error: unknown) => {
      carga = null;
      throw error;
    });
  return carga;
}

/** Coordenadas de un LatLng de Google, venga con métodos o como literal. */
export function aCoordenadas(posicion: PosicionGoogle): Coordenadas {
  const lat = typeof posicion.lat === "function" ? posicion.lat() : posicion.lat;
  const lng = typeof posicion.lng === "function" ? posicion.lng() : posicion.lng;
  return { lat: Number(lat.toFixed(6)), lng: Number(lng.toFixed(6)) };
}

/** Enlace para abrir el punto en Google Maps (no necesita clave). */
export function enlaceGoogleMaps({ lat, lng }: Coordenadas): string {
  return `https://www.google.com/maps/search/?api=1&query=${lat},${lng}`;
}

// --- Búsqueda de lugares y direcciones ---------------------------------------------------------------------------
// Necesitan "Places API (New)" (barra de búsqueda) y "Geocoding API" (dirección ↔ punto) activas en la clave.

/** Parte de una dirección según Google (calle, número, distrito, provincia, departamento…). */
export interface ComponenteDireccion {
  nombre: string;
  corto: string;
  tipos: string[];
}

/** Resultado de buscar una dirección o de leer la dirección de un punto. */
export interface LugarEncontrado {
  coordenadas: Coordenadas;
  /** "Av. José Larco 345" (calle y número) o el nombre del lugar si no tiene calle. */
  direccion: string;
  /** Dirección completa como la escribe Google, para mostrarla. */
  completa: string;
  componentes: ComponenteDireccion[];
}

export interface Sugerencia {
  principal: string;
  secundario: string;
  /** Pide a Google los datos del lugar (cuenta como una sola búsqueda con su token de sesión). */
  elegir: () => Promise<LugarEncontrado>;
}

/** El servicio respondió que la clave no lo tiene permitido (API sin activar o sin permiso en la clave). */
export class ServicioNoHabilitado extends Error {}

interface ComponenteGeocoder {
  long_name: string;
  short_name: string;
  types: string[];
}

interface ResultadoGeocoder {
  geometry: { location: PosicionGoogle };
  formatted_address: string;
  address_components: ComponenteGeocoder[];
}

interface BibliotecaGeocodificacion {
  Geocoder: new () => {
    geocode(peticion: Record<string, unknown>): Promise<{ results: ResultadoGeocoder[] }>;
  };
}

interface ComponenteLugar {
  longText: string | null;
  shortText: string | null;
  types: string[];
}

interface LugarGoogle {
  location?: PosicionGoogle | null;
  formattedAddress?: string | null;
  displayName?: string | null;
  addressComponents?: ComponenteLugar[];
  fetchFields(opciones: { fields: string[] }): Promise<unknown>;
}

interface PrediccionGoogle {
  mainText: { text: string } | null;
  secondaryText: { text: string } | null;
  text: { text: string };
  toPlace(): LugarGoogle;
}

interface BibliotecaLugares {
  AutocompleteSessionToken: new () => object;
  AutocompleteSuggestion: {
    fetchAutocompleteSuggestions(
      peticion: Record<string, unknown>,
    ): Promise<{ suggestions: { placePrediction: PrediccionGoogle | null }[] }>;
  };
}

/** Errores de permiso de Google (REQUEST_DENIED / PERMISSION_DENIED) se distinguen de los de red. */
/**
 * Geocoding (dirección ↔ punto) es solo de respaldo y requiere facturación en Google Cloud. Si Google la rechaza,
 * no se vuelve a pedir en esta visita (evita repetir el mismo error en la consola cada vez que se mueve el pin).
 */
let geocodingDisponible = true;

function traducirError(error: unknown): never {
  const texto = error instanceof Error ? `${error.name} ${error.message}` : String(error);
  if (/DENIED|not (been )?(used|enabled|authorized)|ApiNotActivated|API_KEY/i.test(texto)) {
    throw new ServicioNoHabilitado(texto);
  }
  throw error;
}

function calleDe(componentes: ComponenteDireccion[], respaldo: string): string {
  const de = (tipo: string) => componentes.find((componente) => componente.tipos.includes(tipo));
  const calle = de("route")?.corto;
  if (calle) return [calle, de("street_number")?.nombre].filter(Boolean).join(" ");
  return respaldo.split(",")[0].trim();
}

function desdeGeocoder(resultado: ResultadoGeocoder): LugarEncontrado {
  const componentes = resultado.address_components.map((c) => ({ nombre: c.long_name, corto: c.short_name, tipos: c.types }));
  return {
    coordenadas: aCoordenadas(resultado.geometry.location),
    direccion: calleDe(componentes, resultado.formatted_address),
    completa: resultado.formatted_address,
    componentes,
  };
}

/**
 * Busca una dirección escrita (dentro del Perú). null si no la encuentra.
 * Primero usa la misma búsqueda de lugares que la barra (Places); si falla, intenta con Geocoding.
 */
export async function ubicarDireccion(clave: string, direccion: string): Promise<LugarEncontrado | null> {
  try {
    const [primera] = await sugerirLugares(clave, direccion);
    if (primera) return await primera.elegir();
  } catch {
    // Places no respondió: se intenta con Geocoding
  }
  if (!geocodingDisponible) return null;
  const { Geocoder } = await importar<BibliotecaGeocodificacion>(clave, "geocoding");
  try {
    const { results } = await new Geocoder().geocode({
      address: direccion,
      componentRestrictions: { country: "PE" },
      region: "pe",
      language: "es",
    });
    return results[0] ? desdeGeocoder(results[0]) : null;
  } catch (error) {
    if (error instanceof Error && /ZERO_RESULTS/.test(error.message)) return null;
    geocodingDisponible = false;
    return traducirError(error);
  }
}

/** Dirección de un punto del mapa. null si Google no tiene una. */
export async function direccionDelPunto(clave: string, punto: Coordenadas): Promise<LugarEncontrado | null> {
  if (!geocodingDisponible) return null;
  const { Geocoder } = await importar<BibliotecaGeocodificacion>(clave, "geocoding");
  try {
    const { results } = await new Geocoder().geocode({ location: punto, language: "es" });
    // El primero suele ser la dirección exacta (calle y número); se evita un resultado de solo "Perú"
    const util = results.find((resultado) => resultado.address_components.some((c) => c.types.includes("route")));
    const elegido = util ?? results[0];
    return elegido ? desdeGeocoder(elegido) : null;
  } catch (error) {
    if (error instanceof Error && /ZERO_RESULTS/.test(error.message)) return null;
    geocodingDisponible = false;
    return traducirError(error);
  }
}

let tokenSesion: object | null = null;

/** Sugerencias de lugares y direcciones del Perú mientras se escribe en la barra de búsqueda. */
export async function sugerirLugares(clave: string, texto: string, cerca?: Coordenadas): Promise<Sugerencia[]> {
  const { AutocompleteSuggestion, AutocompleteSessionToken } = await importar<BibliotecaLugares>(clave, "places");
  tokenSesion ??= new AutocompleteSessionToken();
  const sesion = tokenSesion;
  try {
    const { suggestions } = await AutocompleteSuggestion.fetchAutocompleteSuggestions({
      input: texto,
      includedRegionCodes: ["pe"],
      language: "es",
      region: "pe",
      sessionToken: sesion,
      ...(cerca ? { locationBias: { center: cerca, radius: 30_000 } } : {}),
    });
    return suggestions.flatMap(({ placePrediction: prediccion }) => {
      if (!prediccion) return [];
      return [
        {
          principal: prediccion.mainText?.text ?? prediccion.text.text,
          secundario: prediccion.secondaryText?.text ?? "",
          elegir: async () => {
            tokenSesion = null; // la sesión termina al elegir
            const lugar = prediccion.toPlace();
            try {
              await lugar.fetchFields({ fields: ["location", "formattedAddress", "addressComponents", "displayName"] });
            } catch (error) {
              return traducirError(error);
            }
            if (!lugar.location) throw new Error("El lugar no tiene ubicación");
            const componentes = (lugar.addressComponents ?? []).map((c) => ({
              nombre: c.longText ?? "",
              corto: c.shortText ?? c.longText ?? "",
              tipos: c.types,
            }));
            const completa = lugar.formattedAddress ?? "";
            const tieneCalle = componentes.some((c) => c.tipos.includes("route"));
            return {
              coordenadas: aCoordenadas(lugar.location),
              direccion: tieneCalle ? calleDe(componentes, completa) : (lugar.displayName ?? calleDe(componentes, completa)),
              completa,
              componentes,
            };
          },
        },
      ];
    });
  } catch (error) {
    return traducirError(error);
  }
}
