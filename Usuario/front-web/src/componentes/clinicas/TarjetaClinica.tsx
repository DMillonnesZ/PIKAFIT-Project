import { Link } from "react-router-dom";
import { IconoCheck, IconoChevron, IconoQr, IconoRuta, IconoUbicacion } from "@/componentes/ui/Iconos";
import { rutaClinica } from "@/rutas/rutas";
import type { ClinicaResumen, OrigenClinicas } from "@/tipos/clinicas";
import { EstadoAbierta } from "./EstadoAbierta";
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
  /** Bloquea el botón mientras se pide la atención en otra clínica. */
  ocupado: boolean;
  onPedirAtencion: () => void;
}

/** Tarjeta de una clínica afiliada: foto, si está abierta, dirección, distancia y el botón para pedir la atención. */
export function TarjetaClinica({ clinica, origen, masCercana, atencionAqui, pidiendo, ocupado, onPedirAtencion }: Props) {
  const enlace = rutaClinica(clinica.identificador);
  const direccion = [clinica.direccion, clinica.distrito].filter(Boolean).join(", ");
  const distancia = clinica.distancia_texto
    ? `a ${clinica.distancia_texto} de ${origen === "sede" ? "tu sede" : "tu ubicación"}`
    : null;

  return (
    <article className={`${estilos.tarjeta} ${masCercana ? estilos.destacada : ""}`}>
      <div className={estilos.foto}>
        <FotoClinica url={clinica.foto_url} nombre={clinica.nombre} />
        <span className={estilos.estado}>
          <EstadoAbierta abierta={clinica.abierta_ahora} />
        </span>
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

        {atencionAqui ? (
          <Link to={enlace} className={`${estilos.accion} ${estilos.pedida}`}>
            <IconoCheck />
            Atención pedida para hoy
          </Link>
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
