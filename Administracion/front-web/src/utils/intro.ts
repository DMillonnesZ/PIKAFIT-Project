const CLAVE_INTRO = "pikafit.intro_vista";

/**
 * La intro del rayo se muestra una sola vez por pestaña (al recargar ya no sale)
 * y nunca a quien pidió menos movimiento en su sistema.
 */
export function introYaVista(): boolean {
  try {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return true;
    return sessionStorage.getItem(CLAVE_INTRO) !== null;
  } catch {
    return true; // Sin almacenamiento disponible: mejor no mostrarla
  }
}

export function marcarIntroVista(): void {
  try {
    sessionStorage.setItem(CLAVE_INTRO, "1");
  } catch {
    // Sin almacenamiento: se volvería a mostrar al recargar, no pasa nada
  }
}
