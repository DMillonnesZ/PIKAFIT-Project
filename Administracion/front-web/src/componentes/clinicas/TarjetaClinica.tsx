import { IconoClinicas, IconoReloj, IconoUbicacion } from "@/componentes/ui/Iconos";
import type { Clinica } from "@/tipos/clinicas";
import { estadoClinica } from "@/utils/clinicas";
import { zonaDe } from "@/utils/sedes";
import estilos from "./TarjetaClinica.module.css";

interface Props {
  clinica: Clinica;
  elegida: boolean;
  onElegir: () => void;
}

/** Clínica en la lista de la izquierda: foto, nombre, estado, dirección y horario. */
export function TarjetaClinica({ clinica, elegida, onElegir }: Props) {
  const estado = estadoClinica(clinica);
  return (
    <button
      type="button"
      className={`${estilos.tarjeta} ${elegida ? estilos.elegida : ""} ${clinica.activa ? "" : estilos.inactiva}`}
      aria-current={elegida ? "true" : undefined}
      onClick={onElegir}
    >
      {clinica.foto_url ? (
        <img className={estilos.foto} src={clinica.foto_url} alt="" loading="lazy" />
      ) : (
        <span className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
          <IconoClinicas tamano={22} />
        </span>
      )}
      <span className={estilos.textos}>
        <span className={estilos.nombre}>{clinica.nombre}</span>
        <span className={`${estilos.estado} ${estado.tono === "inactiva" ? "" : estilos[estado.tono]}`}>
          <span className={estilos.punto} aria-hidden="true" />
          {estado.texto}
        </span>
        <span className={estilos.dato}>
          <IconoUbicacion tamano={13} />
          <span>
            {clinica.direccion}, {zonaDe(clinica)}
          </span>
        </span>
        <span className={estilos.dato}>
          <IconoReloj tamano={13} />
          <span>{clinica.horario_resumen}</span>
        </span>
      </span>
    </button>
  );
}
