import type { CSSProperties } from "react";
import { IconoEtiqueta, IconoPesa, IconoSedes } from "@/componentes/ui/Iconos";
import { MenuAcciones, type AccionMenu } from "@/componentes/ui/MenuAcciones";
import type { Maquina } from "@/tipos/maquinas";
import { InsigniaMaquina } from "./InsigniaMaquina";
import estilos from "./TarjetaMaquina.module.css";

interface Props {
  maquina: Maquina;
  acciones: readonly AccionMenu[];
  onVerDetalles: () => void;
  onEditar: () => void;
  retraso?: number;
}

/**
 * Máquina en la grilla: foto con su estado, nombre, categoría, sede y marca. En mantenimiento se ve gris y apagada;
 * fuera de servicio, además, con el texto atenuado (ninguna de las dos se ofrece al socio).
 */
export function TarjetaMaquina({ maquina, acciones, onVerDetalles, onEditar, retraso = 0 }: Props) {
  const apagada = maquina.estado === "mantenimiento" ? estilos.mantenimiento : "";
  const fuera = maquina.estado === "fuera_servicio" ? `${estilos.mantenimiento} ${estilos.fuera}` : "";
  return (
    <article
      className={`${estilos.tarjeta} ${apagada} ${fuera} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
    >
      <div className={estilos.marco}>
        {maquina.foto_url ? (
          <img className={estilos.foto} src={maquina.foto_url} alt="" loading="lazy" />
        ) : (
          <span className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
            <IconoPesa tamano={40} />
          </span>
        )}
        <span className={estilos.insignia}>
          <InsigniaMaquina estado={maquina.estado} texto={maquina.estado_texto} />
        </span>
      </div>

      <div className={estilos.cuerpo}>
        <h3 className={estilos.nombre} title={maquina.nombre}>
          {maquina.nombre}
        </h3>
        <p className={estilos.categoria}>
          {[maquina.categoria?.nombre, textoGrupos(maquina)].filter(Boolean).join(" · ")}
        </p>
        <p className={estilos.dato}>
          <IconoSedes tamano={14} />
          <span>{maquina.sede?.nombre ?? "Sin sede"}</span>
        </p>
        <p className={estilos.dato}>
          <IconoEtiqueta tamano={14} />
          <span>{maquina.marca || "Sin marca registrada"}</span>
        </p>
      </div>

      <div className={estilos.acciones}>
        <button type="button" className={estilos.detalles} onClick={onVerDetalles}>
          Ver detalles
        </button>
        <button type="button" className={estilos.editar} onClick={onEditar}>
          Editar
        </button>
        <MenuAcciones etiqueta={`Más acciones de ${maquina.nombre}`} acciones={acciones} />
      </div>
    </article>
  );
}

/** "Piernas, Glúteos" o, con más de dos, "Piernas, Glúteos +2". */
function textoGrupos(maquina: Maquina): string {
  const nombres = maquina.grupos_musculares.map((grupo) => grupo.nombre);
  return nombres.length > 2 ? `${nombres.slice(0, 2).join(", ")} +${nombres.length - 2}` : nombres.join(", ");
}
