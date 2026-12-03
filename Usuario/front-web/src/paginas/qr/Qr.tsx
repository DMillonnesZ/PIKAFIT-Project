import { useCallback, useEffect, useRef, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { CodigoQr } from "@/componentes/ui/CodigoQr";
import { IconoQr, IconoReloj, IconoRenovar } from "@/componentes/ui/Iconos";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { paseServicio, type Pase } from "@/servicios/paseServicio";
import estilos from "./Qr.module.css";

/** Lo que dura un pase si el servidor no lo dice. */
const SEGUNDOS_PASE = 60;

/**
 * Mi pase: el QR de un solo uso que el lector de la sede lee para registrar la asistencia. Dura un minuto: al vencer
 * se pide otro solo. Mientras la pestaña está oculta no se pide ninguno.
 */
function MiPase() {
  const [pase, setPase] = useState<Pase | null>(null);
  // Cuándo vence, con el reloj de este equipo: si se usara la hora del servidor, un reloj adelantado o atrasado lo
  // daría por vencido al llegar y se pediría uno tras otro
  const [vence, setVence] = useState(0);
  const [restantes, setRestantes] = useState(0);
  const [error, setError] = useState("");
  const [renovando, setRenovando] = useState(false);
  const pidiendo = useRef(false);

  const pedir = useCallback(async () => {
    if (pidiendo.current || document.visibilityState !== "visible") return;
    pidiendo.current = true;
    setRenovando(true);
    try {
      const nuevo = await paseServicio.generar();
      const segundos = nuevo.segundos > 0 ? nuevo.segundos : SEGUNDOS_PASE;
      setPase(nuevo);
      setVence(Date.now() + segundos * 1000);
      setRestantes(segundos);
      setError("");
    } catch (causa) {
      setError(ErrorApi.desde(causa).message);
    } finally {
      pidiendo.current = false;
      setRenovando(false);
    }
  }, []);

  useEffect(() => {
    const primero = window.setTimeout(() => void pedir(), 0);
    const alVolver = () => {
      if (document.visibilityState === "visible") void pedir();
    };
    document.addEventListener("visibilitychange", alVolver);
    return () => {
      window.clearTimeout(primero);
      document.removeEventListener("visibilitychange", alVolver);
    };
  }, [pedir]);

  // Cuenta regresiva: al llegar a 0 se pide otro
  useEffect(() => {
    if (!pase) return;
    const reloj = window.setInterval(() => {
      const quedan = Math.max(0, Math.round((vence - Date.now()) / 1000));
      setRestantes(quedan);
      if (quedan === 0) void pedir();
    }, 500);
    return () => window.clearInterval(reloj);
  }, [pase, vence, pedir]);

  const cargando = !pase || renovando;
  const final = pase !== null && restantes <= 10;

  return (
    <section className={`${estilos.tarjeta} ${estilos.pase} anim-entrar-arriba`} aria-labelledby="qr-pase">
      <span className={estilos.insignia} aria-hidden="true">
        <IconoQr tamano={26} />
      </span>
      <h2 id="qr-pase" className={estilos.subtitulo}>
        Pase del socio
      </h2>
      <p className={estilos.detalle}>Muestra este código QR en la entrada del gimnasio para acceder.</p>
      {error && <Alerta>{error}</Alerta>}

      {/* QR con esquinas amarillas; mientras se genera, las esquinas laten y una luz lo recorre */}
      <div className={`${estilos.marco} ${cargando ? estilos.cargando : ""}`} aria-busy={cargando}>
        <span className={estilos.esquinas} aria-hidden="true" />
        <div className={estilos.qr}>
          {pase && (
            <div key={pase.qr} className={estilos.qrNuevo}>
              <CodigoQr texto={pase.qr} etiqueta="Tu pase de asistencia" />
            </div>
          )}
          {cargando && <span className={`${estilos.girando} anim-girar`} aria-hidden="true" />}
        </div>
      </div>

      <p className={`${estilos.cuenta} ${final ? estilos.cuentaFinal : ""}`} aria-live="polite">
        <IconoReloj tamano={20} />
        {pase ? (
          <span>
            Cambia en <strong>{restantes} s</strong>
          </span>
        ) : (
          <span>Generando tu pase…</span>
        )}
      </p>
      <button type="button" className={estilos.secundario} onClick={() => void pedir()} disabled={renovando}>
        <IconoRenovar tamano={18} />
        Generar otro
      </button>
    </section>
  );
}

/** QR: el pase del socio para la asistencia en la sede. */
export function Qr() {
  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <header>
        <p className={estilos.antetitulo}>Tu acceso</p>
        <h1 className={estilos.titulo}>QR</h1>
      </header>
      {/* Mi pase, sobre el QR */}
      <div className={estilos.barra}>
        <span className={estilos.mipase}>
          <IconoQr tamano={18} />
          Mi pase
        </span>
      </div>
      <MiPase />
    </div>
  );
}
