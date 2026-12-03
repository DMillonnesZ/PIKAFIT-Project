import { useState } from "react";
import { Link } from "react-router-dom";
import {
  IconoCalendario,
  IconoChevron,
  IconoQr,
  IconoReloj,
  IconoRuta,
  IconoUbicacion,
} from "@/componentes/ui/Iconos";
import { rutaClinica } from "@/rutas/rutas";
import type { ClinicaResumen, OrigenClinicas } from "@/tipos/clinicas";
import { FotoClinica } from "./FotoClinica";
import estilos from "./TarjetaClinica.module.css";

interface Props {
  clinica: ClinicaResumen;
  origen: OrigenClinicas;
  /** La primera de la lista: se resalta como la más cercana. */
  masCercana: boolean;
  /** El socio ya pidió su atención en esta clínica (hoy). */
  atencionAqui: boolean;
  pidiendo: boolean;
  cancelando: boolean;
  /** Bloquea el botón mientras se pide la atención en otra clínica. */
  ocupado: boolean;
  onPedirAtencion: () => void;
  onCancelarAtencion: () => void;
}

/**
 * Tarjeta de una clínica afiliada: foto, dirección, distancia y el botón para pedir la atención. La del centro del
 * carrusel lleva un borde amarillo fino. Cerrada: en gris con "Sin servicio" en diagonal sobre la foto.
 */
export function TarjetaClinica({
  clinica,
  origen,
  masCercana,
  atencionAqui,
  pidiendo,
  cancelando,
  ocupado,
  onPedirAtencion,
  onCancelarAtencion,
}: Props) {
  const [confirmando, setConfirmando] = useState(false);
  const enlace = rutaClinica(clinica.identificador);
  const abierta = clinica.abierta_ahora;
  const direccion = [clinica.direccion, clinica.distrito].filter(Boolean).join(", ");
  const distancia = clinica.distancia_texto
    ? `a ${clinica.distancia_texto} de ${origen === "sede" ? "tu sede" : "tu ubicación"}`
    : null;
  // Con la atención pedida aquí, la tarjeta (borde e insignia "Más cercana") pasa al ámbar del botón
  const clases = [estilos.tarjeta, abierta ? "" : estilos.cerrada, atencionAqui ? estilos.conAtencion : ""];

  return (
    <article className={clases.filter(Boolean).join(" ")}>
      <div className={estilos.foto}>
        <FotoClinica url={clinica.foto_url} nombre={clinica.nombre} />
        {!abierta && <span className={estilos.sinServicio}>Sin servicio</span>}
        {masCercana && <span className={estilos.cercana}>Más cercana</span>}
      </div>

      <div className={estilos.cuerpo}>
        <h2 className={estilos.nombre}>
          {/* El enlace cubre toda la tarjeta: se puede pulsar en cualquier parte */}
          <Link to={enlace} className={estilos.enlace}>
            {clinica.nombre}
          </Link>
          <IconoChevron />
        </h2>
        <p className={estilos.dato}>
          <IconoUbicacion tamano={16} />
          <span>{direccion}</span>
        </p>
        {distancia && (
          <p className={estilos.dato}>
            <IconoRuta tamano={16} />
            <span>{distancia}</span>
          </p>
        )}

        {atencionAqui && confirmando ? (
          <div className={estilos.confirmar} aria-live="polite">
            <span>¿Cancelar tu atención?</span>
            <button
              type="button"
              className={estilos.si}
              onClick={() => {
                setConfirmando(false);
                onCancelarAtencion();
              }}
            >
              Sí
            </button>
            <button type="button" className={estilos.no} onClick={() => setConfirmando(false)}>
              No
            </button>
          </div>
        ) : atencionAqui ? (
          // Atención pedida: el botón pasa a verde (calendario, texto y flecha); tocarlo ofrece cancelarla
          <button
            type="button"
            className={estilos.pedida}
            onClick={() => setConfirmando(true)}
            disabled={cancelando}
            title="Toca para cancelar tu atención"
          >
            <IconoCalendario tamano={18} />
            {cancelando ? "Cancelando…" : "Atención pedida para hoy"}
            <span className={estilos.pedidaFlecha} aria-hidden="true">
              <IconoChevron tamano={16} />
            </span>
          </button>
        ) : (
          // Fuera de su horario no se pide: la recepción no atiende ni genera el QR (el back también lo rechaza)
          <button
            type="button"
            className={estilos.accion}
            onClick={onPedirAtencion}
            disabled={pidiendo || ocupado || !abierta}
            aria-busy={pidiendo || undefined}
            title={abierta ? undefined : `Atiende: ${clinica.horario_resumen}`}
          >
            {pidiendo ? (
              <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" />
            ) : abierta ? (
              <IconoQr />
            ) : (
              <IconoReloj />
            )}
            {abierta ? "Pedir atención" : "Fuera de horario"}
          </button>
        )}
      </div>
    </article>
  );
}
