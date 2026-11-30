/**
 * "Continuar con Google" con Google Identity Services: el script se descarga solo cuando el login lo pide y se
 * reutiliza. Google entrega un token firmado (credential) que el back verifica; el front no guarda nada de Google.
 * Solo se tipa lo que usa la app.
 */

interface RespuestaCredencial {
  credential: string;
}

interface OpcionesBoton {
  type: "standard";
  theme: "filled_black" | "outline" | "filled_blue";
  size: "large";
  shape: "pill";
  text: "continue_with";
  logo_alignment: "left" | "center";
  width: number;
  locale: string;
}

export interface IdentidadGoogle {
  initialize(opciones: {
    client_id: string;
    callback: (respuesta: RespuestaCredencial) => void;
    ux_mode: "popup";
    auto_select: false;
    cancel_on_tap_outside: true;
  }): void;
  renderButton(contenedor: HTMLElement, opciones: OpcionesBoton): void;
}

declare global {
  interface Window {
    google?: { accounts?: { id?: IdentidadGoogle } };
  }
}

const URL_SCRIPT = "https://accounts.google.com/gsi/client";
let carga: Promise<IdentidadGoogle> | null = null;

/** Descarga el script de Google una sola vez. Si falla (sin internet o bloqueado), se puede volver a intentar. */
export function cargarGoogle(): Promise<IdentidadGoogle> {
  carga ??= new Promise<IdentidadGoogle>((resolver, rechazar) => {
    const listo = () => {
      const id = window.google?.accounts?.id;
      if (id) resolver(id);
      else rechazar(new Error("Google Identity Services no quedó disponible"));
    };
    if (window.google?.accounts?.id) {
      listo();
      return;
    }
    const script = document.createElement("script");
    script.src = URL_SCRIPT;
    script.async = true;
    script.defer = true;
    script.onload = listo;
    script.onerror = () => rechazar(new Error("No se pudo cargar Google Identity Services"));
    document.head.appendChild(script);
  }).catch((error: unknown) => {
    carga = null;
    throw error;
  });
  return carga;
}

/**
 * Correo de la cuenta de Google que eligió la persona, leído del token SIN verificarlo: solo sirve para dejarlo
 * escrito en "Activa tu cuenta". Quien verifica el token es el back.
 */
export function correoDelToken(credencial: string): string {
  try {
    const parte = (credencial.split(".")[1] ?? "").replace(/-/g, "+").replace(/_/g, "/");
    const base64 = parte.padEnd(Math.ceil(parte.length / 4) * 4, "=");
    const bytes = Uint8Array.from(atob(base64), (letra) => letra.charCodeAt(0));
    const datos: unknown = JSON.parse(new TextDecoder().decode(bytes));
    return typeof datos === "object" && datos !== null && "email" in datos && typeof datos.email === "string"
      ? datos.email
      : "";
  } catch {
    return "";
  }
}
