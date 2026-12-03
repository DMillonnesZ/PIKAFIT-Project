/**
 * Maps JavaScript API de Google para el mapa de "Cómo llegar": el script se descarga solo cuando el mapa lo pide y se
 * reutiliza. Si la llave es rechazada (no válida, sin la API activada o desde una URL no permitida), Google llama a
 * gm_authFailure: se avisa para mostrar el otro mapa.
 */

declare global {
  interface Window {
    __pikafitMapasListos?: () => void;
    gm_authFailure?: () => void;
  }
}

let carga: Promise<void> | null = null;
let rechazada = false;
const alFallar = new Set<() => void>();

/** Google ya rechazó la llave en esta visita: no se vuelve a intentar el mapa de Google. */
export function googleRechazoLaLlave(): boolean {
  return rechazada;
}

/** Descarga el script una sola vez. Si falla (sin internet o bloqueado), se puede volver a intentar. */
export function cargarGoogleMapas(llave: string): Promise<void> {
  if (typeof google !== "undefined" && "importLibrary" in (google.maps ?? {})) {
    return Promise.resolve();
  }
  carga ??= new Promise<void>((resolver, rechazar) => {
    window.__pikafitMapasListos = () => resolver();
    window.gm_authFailure = () => {
      rechazada = true;
      alFallar.forEach((avisar) => avisar());
    };
    const parametros = new URLSearchParams({
      key: llave,
      v: "weekly",
      loading: "async",
      language: "es",
      region: "PE",
      callback: "__pikafitMapasListos",
    });
    const script = document.createElement("script");
    script.src = `https://maps.googleapis.com/maps/api/js?${parametros.toString()}`;
    script.async = true;
    script.onerror = () => {
      carga = null;
      script.remove();
      rechazar(new Error("No se pudo cargar Google Maps"));
    };
    document.head.appendChild(script);
  });
  return carga;
}

/** Avisa si Google rechaza la llave. Devuelve la función para dejar de escuchar. */
export function siGoogleRechazaLaLlave(avisar: () => void): () => void {
  alFallar.add(avisar);
  return () => {
    alFallar.delete(avisar);
  };
}
