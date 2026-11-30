import { useState } from "react";
import { Link } from "react-router-dom";
import { IconoCheck, IconoChevron, IconoQr, IconoRuta, IconoUbicacion } from "@/componentes/ui/Iconos";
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
 * Tarjeta de una clínica afiliada: foto, dirección, distancia y el botón para pedir la atención. Abierta: borde
 * amarillo. Cerrada: en gris con la franja "Sin servicio" de esquina a esquina (no hace falta marcar las abiertas).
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
  const clases = [estilos.tarjeta, abierta ? "" : estilos.cerrada, masCercana && abierta ? estilos.destacada : ""];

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
          // Atención pedida: el botón pasa a verde; tocarlo ofrece cancelarla
          <button
            type="button"
            className={estilos.pedida}
            onClick={() => setConfirmando(true)}
            disabled={cancelando}
            title="Toca para cancelar tu atención"
          >
            <span className={estilos.pedidaIcono} aria-hidden="true">
              <IconoCheck tamano={16} />
            </span>
            {cancelando ? "Cancelando…" : "Atención pedida para hoy"}
          </button>
        ) : (
          <button
            type="button"
            className={estilos.accion}
            onClick={onPedirAtencion}
            disabled={pidiendo || ocupado}
            aria-busy={pidiendo || undefined}
          >
            {pidiendo ? <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" /> : <IconoQr />}
            Pedir atención
          </button>
        )}
      </div>
    </article>
  );
}
