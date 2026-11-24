import { useEffect, useState } from "react";
import { IconoCerrar, IconoCheck, IconoEscanear, IconoRenovar } from "@/componentes/ui/Iconos";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Atencion, QrAtencion } from "@/tipos/recepcion";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { iniciales } from "@/utils/nombres";
import { horaDe } from "@/utils/tiempo";
import estilos from "./TarjetaAtencion.module.css";

interface Props {
  /** La solicitud elegida (null: aún no se elige ninguna). */
  atencion: Atencion | null;
  /** El socio escaneó el QR (con la atención ya atendida): la lista y el historial se actualizan. */
  onAtendida: (atencion: Atencion) => void;
  /** Cierra la tarjeta para atender al siguiente. */
  onCerrar: () => void;
}

const CONSULTA_MS = 2000; // cada cuánto se pregunta si el socio ya escaneó

function restante(segundos: number): string {
  const minutos = Math.floor(segundos / 60);
  return `${minutos}:${String(segundos % 60).padStart(2, "0")}`;
}

/**
 * Tarjeta del socio en atención: al elegirlo se genera su QR; el socio lo escanea con la app y la tarjeta lo
 * muestra atendido (consulta el estado cada 2 segundos). Si el QR vence, se genera otro.
 */
export function TarjetaAtencion({ atencion, onAtendida, onCerrar }: Props) {
  if (!atencion) {
    return (
      <section className={`${estilos.tarjeta} ${estilos.vacia}`}>
        <Cabecera />
        <div className={estilos.marcoVacio}>
          <span className={estilos.iconoVacio}>
            <IconoEscanear tamano={40} />
          </span>
          <p>Elige un socio de las solicitudes para generar su QR de atención.</p>
        </div>
      </section>
    );
  }
  return <ConQr key={atencion.codigo} atencion={atencion} onAtendida={onAtendida} onCerrar={onCerrar} />;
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

function ConQr({ atencion, onAtendida, onCerrar }: Props & { atencion: Atencion }) {
  const [qr, setQr] = useState<QrAtencion | null>(null);
  // Si ya está atendida (se volvió a esta pestaña) no se genera otro QR
  const [generando, setGenerando] = useState(atencion.estado === "pendiente");
  const [error, setError] = useState("");
  const [actual, setActual] = useState<Atencion>(atencion);
  const [ahora, setAhora] = useState(() => Date.now());
  const [intento, setIntento] = useState(0);
  const [cancelada, setCancelada] = useState(false);

  // Al elegir al socio (y con "Generar nuevo QR") se pide un QR nuevo
  useEffect(() => {
    if (atencion.estado !== "pendiente") return;
    let vigente = true;
    recepcionServicio
      .generarQr(atencion.codigo)
      .then((nuevo) => {
        if (!vigente) return;
        setQr(nuevo);
        setError("");
        setAhora(Date.now());
      })
      .catch((fallo: unknown) => {
        if (vigente) setError(mensajeParaMostrar(ErrorApi.desde(fallo)));
      })
      .finally(() => {
        if (vigente) setGenerando(false);
      });
    return () => {
      vigente = false;
    };
  }, [atencion.codigo, atencion.estado, intento]);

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

  const socio = actual.socio;
  return (
    <section className={`${estilos.tarjeta} anim-entrar-arriba`}>
      <Cabecera />

      <div className={estilos.socio}>
        <span className={estilos.avatar} aria-hidden="true">
          {socio ? iniciales(socio.nombre_completo) : "?"}
        </span>
        <div className={estilos.datos}>
          <p className={estilos.nombre}>{socio?.nombre_completo ?? "Socio eliminado"}</p>
          <p className={estilos.dni}>
            {socio ? `DNI ${socio.dni}` : ""} · Pidió su atención a las {horaDe(actual.creada_en)}
          </p>
          {/* De la membresía solo se sabe si se le puede atender; el plan es del gimnasio */}
          {actual.habilitado !== null && (
            <p className={estilos.etiquetas}>
              <span className={actual.habilitado ? estilos.habilitado : estilos.noHabilitado}>
                {actual.habilitado ? "Membresía en curso" : "Sin membresía en curso"}
              </span>
            </p>
          )}
        </div>
        <button type="button" className={estilos.cerrar} onClick={onCerrar} aria-label="Cerrar y atender a otro socio">
          <IconoCerrar tamano={18} />
        </button>
      </div>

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
              <IconoCheck tamano={36} />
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
            {actual.atendida_en ? `Escaneó el QR a las ${horaDe(actual.atendida_en)}` : "Escaneó el QR"}
            {actual.atendida_por ? ` · Generado por ${actual.atendida_por}` : ""}
          </p>
          <button type="button" className={estilos.primario} onClick={onCerrar}>
            Atender al siguiente
          </button>
        </div>
      ) : error ? (
        <div className={estilos.estadoError} role="alert">
          <p>{error}</p>
          {/* Sin membresía en curso no sirve reintentar: el back lo vuelve a rechazar */}
          {!cancelada && actual.habilitado !== false && (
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
