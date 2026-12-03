import { useEffect, useState } from "react";
import { IconoCheck, IconoEscanear, IconoRenovar, IconoReloj } from "@/componentes/ui/Iconos";
import { MarcoQrFoto } from "@/componentes/ui/MarcoQrFoto";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Atencion, QrAtencion } from "@/tipos/recepcion";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { horaDe } from "@/utils/tiempo";
import estilos from "./TarjetaAtencion.module.css";

interface Props {
  /** La solicitud elegida (null: aún no se elige ninguna). */
  atencion: Atencion | null;
  /** Se generó un QR nuevo: la lista de solicitudes se actualiza. */
  onQrGenerado: () => void;
  /** El socio escaneó el QR (con la atención ya atendida): la lista y el historial se actualizan. */
  onAtendida: (atencion: Atencion) => void;
  /** "Atender al siguiente": deja la tarjeta lista para elegir otro socio. */
  onCerrar: () => void;
  /** La clínica está fuera de su horario: cuándo abre y su horario (null: atiende ahora). */
  cerrada?: { proximaApertura: string; horario: string } | null;
}

const CONSULTA_MS = 2000; // cada cuánto se pregunta si el socio ya escaneó

function restante(segundos: number): string {
  const minutos = Math.floor(segundos / 60);
  return `${minutos}:${String(segundos % 60).padStart(2, "0")}`;
}

/**
 * QR del socio en atención: al elegirlo en las solicitudes (que lo marcan "En atención") se genera su QR; el socio lo
 * escanea con la app y la tarjeta lo muestra atendido (consulta el estado cada 2 segundos). Si el QR vence, se
 * genera otro. Para atender a otro socio basta con elegirlo en la lista.
 */
export function TarjetaAtencion({ atencion, onQrGenerado, onAtendida, onCerrar, cerrada = null }: Props) {
  if (cerrada && atencion?.estado !== "atendida") {
    return (
      <section className={`${estilos.tarjeta} ${estilos.vacia}`}>
        <Cabecera />
        <div className={`${estilos.marcoVacio} ${estilos.marcoCerrado}`}>
          <MarcoQrFoto apagado />
        </div>
        <div className={estilos.estadoCerrada} role="status">
          <p className={estilos.tituloCerrada}>
            <IconoReloj tamano={20} />
            Fuera del horario de atención
          </p>
          <p className={estilos.ayuda}>
            {cerrada.proximaApertura || "La clínica no atiende en este momento"}. Los QR se generan cuando atiende.
          </p>
          {cerrada.horario && <p className={estilos.horario}>Horario: {cerrada.horario}</p>}
        </div>
      </section>
    );
  }
  if (!atencion) {
    return (
      <section className={`${estilos.tarjeta} ${estilos.vacia}`}>
        <Cabecera />
        <div className={estilos.marcoVacio}>
          <MarcoQrFoto />
        </div>
        <p className={estilos.avisoVacio}>Elige un socio de las solicitudes para generar su QR de atención.</p>
      </section>
    );
  }
  return (
    <ConQr
      key={atencion.codigo}
      atencion={atencion}
      onQrGenerado={onQrGenerado}
      onAtendida={onAtendida}
      onCerrar={onCerrar}
    />
  );
}

function Cabecera() {
  return (
    <div className={estilos.cabecera}>
      <h2 className={estilos.titulo}>
        <span className={estilos.iconoTitulo}>
          <IconoEscanear tamano={28} />
        </span>
        QR de atención del socio
      </h2>
      <p className={estilos.ayuda}>El socio escanea este código con la app PikaFit para registrar su atención.</p>
    </div>
  );
}

function ConQr({ atencion, onQrGenerado, onAtendida, onCerrar }: Props & { atencion: Atencion }) {
  const [qr, setQr] = useState<QrAtencion | null>(null);
  // Si ya está atendida (se volvió a esta pestaña) no se genera otro QR
  const [generando, setGenerando] = useState(atencion.estado === "pendiente");
  const [error, setError] = useState("");
  const [actual, setActual] = useState<Atencion>(atencion);
  const [ahora, setAhora] = useState(() => Date.now());
  const [intento, setIntento] = useState(0);
  const [cancelada, setCancelada] = useState(false);

  // Al elegir al socio (y con "Generar nuevo QR") se pide un QR nuevo. Se espera un instante antes de pedirlo: si
  // la tarjeta se monta dos veces seguidas (modo estricto de React en desarrollo) sale una sola petición; con dos,
  // el back guardaría el segundo QR y en pantalla podría quedar el primero, que ya no sirve
  useEffect(() => {
    if (atencion.estado !== "pendiente") return;
    let vigente = true;
    const espera = window.setTimeout(() => {
      recepcionServicio
        .generarQr(atencion.codigo)
        .then((nuevo) => {
          if (!vigente) return;
          setQr(nuevo);
          setError("");
          setAhora(Date.now());
          onQrGenerado();
        })
        .catch((fallo: unknown) => {
          if (vigente) setError(mensajeParaMostrar(ErrorApi.desde(fallo)));
        })
        .finally(() => {
          if (vigente) setGenerando(false);
        });
    }, 0);
    return () => {
      vigente = false;
      window.clearTimeout(espera);
    };
  }, [atencion.codigo, atencion.estado, intento, onQrGenerado]);

  const atendida = actual.estado === "atendida";
  const segundos = qr ? Math.max(0, Math.round((Date.parse(qr.expira_en) - ahora) / 1000)) : 0;
  const vencido = Boolean(qr) && segundos === 0 && !atendida;

  // Cuenta regresiva del QR
  useEffect(() => {
    if (!qr || atendida) return;
    const reloj = window.setInterval(() => setAhora(Date.now()), 1000);
    return () => window.clearInterval(reloj);
  }, [qr, atendida]);

  // ¿Ya lo escaneó? Se pregunta mientras el QR está vigente
  useEffect(() => {
    if (!qr || atendida || vencido) return;
    const control = new AbortController();
    const reloj = window.setInterval(() => {
      recepcionServicio
        .atencion(atencion.codigo, { signal: control.signal })
        .then((estado) => {
          setActual(estado);
          if (estado.estado === "atendida") onAtendida(estado);
        })
        .catch((fallo: unknown) => {
          if (esCancelacion(fallo)) return;
          const problema = ErrorApi.desde(fallo);
          if (problema.codigo === "NO_ENCONTRADO") {
            setCancelada(true);
            setError("El socio canceló su solicitud o ya venció.");
            setQr(null);
          }
        });
    }, CONSULTA_MS);
    return () => {
      control.abort();
      window.clearInterval(reloj);
    };
  }, [qr, atendida, vencido, atencion.codigo, onAtendida]);

  function generarOtro() {
    setGenerando(true);
    setIntento((valor) => valor + 1);
  }

  // El socio en atención ya está marcado en la lista de solicitudes: aquí solo va su QR
  const nombre = actual.socio?.nombre_completo;
  return (
    <section
      className={`${estilos.tarjeta} anim-entrar-arriba`}
      aria-label={nombre ? `QR de atención de ${nombre}` : "QR de atención del socio"}
    >
      <Cabecera />

      <div className={estilos.zonaQr}>
        <div className={`${estilos.qr} ${vencido || atendida ? estilos.qrApagado : ""}`}>
          {atendida && !qr ? null : qr && !generando ? (
            // El SVG lo arma el back (segno) con el token del QR
            <div className={estilos.svg} dangerouslySetInnerHTML={{ __html: qr.svg }} />
          ) : (
            <p className={estilos.generando}>{error ? "Sin QR" : "Generando el QR…"}</p>
          )}
          {atendida && (
            <span className={estilos.sello}>
              <IconoCheck tamano={32} />
            </span>
          )}
          {vencido && <span className={estilos.etiquetaVencido}>QR vencido</span>}
        </div>
      </div>

      {atendida ? (
        <div className={estilos.estadoOk} role="status">
          <p className={estilos.estadoTitulo}>
            <IconoCheck tamano={20} />
            ¡Atención registrada!
          </p>
          <p className={estilos.ayuda}>
            {/* Ya no está en las solicitudes: aquí se nombra a quién se atendió */}
            {nombre ?? "El socio"} escaneó el QR
            {actual.atendida_en ? ` a las ${horaDe(actual.atendida_en)}` : ""}
            {actual.atendida_por ? ` · Generado por ${actual.atendida_por}` : ""}
          </p>
          <button type="button" className={estilos.primario} onClick={onCerrar}>
            Atender al siguiente
          </button>
        </div>
      ) : error ? (
        <div className={estilos.estadoError} role="alert">
          <p>{error}</p>
          {!cancelada && (
            <button type="button" className={estilos.secundario} onClick={generarOtro} disabled={generando}>
              <IconoRenovar tamano={16} />
              Reintentar
            </button>
          )}
        </div>
      ) : (
        <div className={estilos.estado}>
          {vencido ? (
            <p className={estilos.vencido} role="alert">
              El QR venció y ya no sirve. Genera uno nuevo y pide al socio que lo escanee otra vez.
            </p>
          ) : (
            <p className={estilos.esperando}>
              <span className={estilos.punto} />
              Esperando que el socio escanee · vence en <strong>{qr ? restante(segundos) : "—"}</strong>
            </p>
          )}
          <button
            type="button"
            className={vencido ? estilos.primario : estilos.secundario}
            onClick={generarOtro}
            disabled={generando}
          >
            <IconoRenovar tamano={16} />
            {generando ? "Generando…" : "Generar nuevo QR"}
          </button>
        </div>
      )}
    </section>
  );
}
