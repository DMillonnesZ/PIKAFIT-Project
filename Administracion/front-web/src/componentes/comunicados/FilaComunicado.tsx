import type { CSSProperties } from "react";
import { IconoCampana, IconoComunicados } from "@/componentes/ui/Iconos";
import { MenuAcciones, type AccionMenu } from "@/componentes/ui/MenuAcciones";
import type { Comunicado } from "@/tipos/comunicados";
import { InsigniaComunicado } from "./InsigniaComunicado";
import estilos from "./FilaComunicado.module.css";
import { textoFecha } from "./textos";

interface Props {
  comunicado: Comunicado;
  acciones: readonly AccionMenu[];
  onAbrir: () => void;
  retraso?: number;
}

/** Comunicado en la lista: imagen, título con su estado, extracto, tipo, para quién y la fecha que importa. */
export function FilaComunicado({ comunicado, acciones, onAbrir, retraso = 0 }: Props) {
  const apagado = comunicado.estado === "archivado" || comunicado.estado === "finalizado";
  return (
    <article
      className={`${estilos.fila} ${apagado ? estilos.apagado : ""} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
    >
      <button type="button" className={estilos.abrir} onClick={onAbrir}>
        <span className={estilos.miniatura}>
          {comunicado.foto_url ? (
            <img src={comunicado.foto_url} alt="" loading="lazy" />
          ) : (
            <IconoComunicados tamano={26} />
          )}
        </span>
        <span className={estilos.cuerpo}>
          <span className={estilos.cabecera}>
            <strong className={estilos.titulo}>{comunicado.titulo}</strong>
            <InsigniaComunicado estado={comunicado.estado} texto={comunicado.estado_texto} />
          </span>
          <span className={estilos.extracto}>{comunicado.mensaje}</span>
          <span className={estilos.meta}>
            <span className={estilos.tipo}>{comunicado.tipo_texto}</span>
            <span>{comunicado.destino}</span>
            <span>{textoFecha(comunicado)}</span>
            {comunicado.notificar && (
              <span className={estilos.aviso} title="Avisa al celular de los socios">
                <IconoCampana tamano={14} />
                {comunicado.notificacion_enviada ? "Aviso enviado" : "Con aviso"}
              </span>
            )}
          </span>
        </span>
      </button>
      <div className={estilos.menu}>
        <MenuAcciones etiqueta={`Acciones de ${comunicado.titulo}`} acciones={acciones} />
      </div>
    </article>
  );
}
