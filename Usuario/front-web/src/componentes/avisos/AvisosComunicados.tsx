import { useEffect, useState } from "react";
import { IconoCelular } from "@/componentes/ui/Iconos";
import { EVENTO_COMUNICADOS_NUEVOS } from "@/contexto/NoLeidosContexto";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "@/rutas/rutas";
import { avisosServicio, type AvisoComunicado } from "@/servicios/avisosServicio";
import estilos from "./AvisosComunicados.module.css";

/** Cada cuánto se buscan comunicados nuevos mientras la web está abierta (y al volver a la pestaña). */
const CADA_MS = 60_000;
/** Si el socio elige "Ahora no", se le vuelve a ofrecer pasados estos días. */
const DIAS_PARA_VOLVER_A_OFRECER = 7;
const CLAVE_DESCARTE = "pikafit.socios.avisos_descartados";
const CLAVE_DESDE = "pikafit.socios.avisos_desde";
const SERVICE_WORKER = "/avisos-sw.js";
const ICONO = "/favicon.png";

function leer(clave: string): string | null {
  try {
    return localStorage.getItem(clave);
  } catch {
    return null;
  }
}

function guardar(clave: string, valor: string): void {
  try {
    localStorage.setItem(clave, valor);
  } catch {
    // Sin almacenamiento: se avisa desde que se abre la web
  }
}

function descartadoHacePoco(): boolean {
  const fecha = Number(leer(CLAVE_DESCARTE));
  return Number.isFinite(fecha) && Date.now() - fecha < DIAS_PARA_VOLVER_A_OFRECER * 86_400_000;
}

/** Notificación del sistema: con el service worker (también en el celular) o, si no hay, la del navegador. */
async function notificar(comunicado: AvisoComunicado): Promise<void> {
  // Al tocarla abre los comunicados con este a la vista
  const url = `${RUTAS.comunicados}?ver=${encodeURIComponent(comunicado.identificador)}`;
  const opciones: NotificationOptions = {
    body: `${comunicado.tipo_texto} · ${comunicado.mensaje.replace(/\s+/g, " ").slice(0, 160)}`,
    icon: ICONO,
    badge: ICONO,
    tag: comunicado.identificador,
    // Con el sonido de notificación del sistema
    silent: false,
    data: { url },
  };
  if ("serviceWorker" in navigator) {
    const registro = await navigator.serviceWorker.register(SERVICE_WORKER);
    await registro.showNotification(comunicado.titulo, opciones);
    return;
  }
  const notificacion = new Notification(comunicado.titulo, opciones);
  notificacion.onclick = () => {
    window.focus();
    window.location.assign(url);
  };
}

/**
 * Comunicados con "Avisar al celular" como notificación del sistema mientras la web está abierta. Con la sesión
 * abierta, ofrece activar el permiso del navegador; con el permiso, busca los nuevos cada minuto y al volver a la
 * pestaña, y muestra cada uno una sola vez.
 */
export function AvisosComunicados() {
  const { estado, socio } = useSesion();
  const soportado = typeof window !== "undefined" && "Notification" in window;
  const [permiso, setPermiso] = useState<NotificationPermission>(soportado ? Notification.permission : "denied");
  const [descartado, setDescartado] = useState(descartadoHacePoco);
  const conectado = estado === "conectado" && socio !== null;

  useEffect(() => {
    if (!conectado || permiso !== "granted" || !socio) return;
    const clave = `${CLAVE_DESDE}.${socio.identificador}`;
    let vigente = true;
    let buscando = false;

    async function revisar() {
      if (buscando || document.visibilityState !== "visible") return;
      buscando = true;
      try {
        const avisos = await avisosServicio.nuevos(leer(clave));
        if (!vigente) return;
        for (const comunicado of avisos.comunicados) await notificar(comunicado);
        guardar(clave, avisos.revisado_en);
        // El número de no leídos se actualiza al instante (y suena la campanita)
        if (avisos.comunicados.length > 0) window.dispatchEvent(new Event(EVENTO_COMUNICADOS_NUEVOS));
      } catch {
        // Sin conexión: se intenta en la siguiente vuelta
      } finally {
        buscando = false;
      }
    }

    void revisar();
    const intervalo = window.setInterval(() => void revisar(), CADA_MS);
    const alVolver = () => void revisar();
    document.addEventListener("visibilitychange", alVolver);
    return () => {
      vigente = false;
      window.clearInterval(intervalo);
      document.removeEventListener("visibilitychange", alVolver);
    };
  }, [conectado, permiso, socio]);

  if (!conectado || !soportado || permiso !== "default" || descartado) return null;

  async function activar() {
    setPermiso(await Notification.requestPermission());
  }

  function descartar() {
    guardar(CLAVE_DESCARTE, String(Date.now()));
    setDescartado(true);
  }

  return (
    <aside className={estilos.aviso} role="dialog" aria-labelledby="avisos-comunicados-titulo">
      <span className={estilos.icono} aria-hidden="true">
        <IconoCelular tamano={20} />
      </span>
      <div className={estilos.textos}>
        <strong id="avisos-comunicados-titulo">¿Te avisamos de los comunicados?</strong>
        <p>
          Promociones, eventos y mantenimientos de tu sede te llegan como notificación mientras tengas PikaFit
          abierto.
        </p>
        <div className={estilos.botones}>
          <button type="button" className={estilos.no} onClick={descartar}>
            Ahora no
          </button>
          <button type="button" className={estilos.si} onClick={() => void activar()}>
            Activar avisos
          </button>
        </div>
      </div>
    </aside>
  );
}
