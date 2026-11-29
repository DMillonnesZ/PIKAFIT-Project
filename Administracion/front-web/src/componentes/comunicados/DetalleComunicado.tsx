import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Boton } from "@/componentes/ui/Boton";
import { IconoReloj } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { comunicadosServicio } from "@/servicios/comunicadosServicio";
import type { Comunicado } from "@/tipos/comunicados";
import { rutaHistorial } from "@/utils/bitacora";
import { formatearFechaHora } from "@/utils/tiempo";
import { InsigniaComunicado } from "./InsigniaComunicado";
import estilos from "./DetalleComunicado.module.css";

interface Props {
  comunicado: Comunicado;
  /** Sube tras cada cambio: recarga el comunicado. */
  version: number;
  /** Gerencia general: enlace a su historial en la bitácora (Reportes > Actividad). */
  conHistorial?: boolean;
  onEditar: (comunicado: Comunicado) => void;
  onCerrar: () => void;
}

/** Detalle: cómo lo verá el socio (imagen, título y mensaje) y sus datos de publicación. */
export function DetalleComunicado({ comunicado: inicial, version, conHistorial = false, onEditar, onCerrar }: Props) {
  const [comunicado, setComunicado] = useState(inicial);
  const identificador = inicial.identificador;

  useEffect(() => {
    const control = new AbortController();
    comunicadosServicio
      .obtener(identificador, { signal: control.signal })
      .then(setComunicado)
      .catch(() => undefined); // se queda con el de la lista
    return () => control.abort();
  }, [identificador, version]);

  const sinPublicar = comunicado.estado === "borrador" || comunicado.estado === "programado";
  const aviso = !comunicado.notificar
    ? "Sin aviso"
    : comunicado.notificacion_enviada
      ? "Enviado"
      : sinPublicar
        ? "Se envía al publicarse"
        : "Pendiente de envío";
  const datos: [string, string][] = [
    ["Para", comunicado.destino],
    ["Publicación", comunicado.fecha_publicacion ? formatearFechaHora(comunicado.fecha_publicacion) : "Sin publicar"],
    ["Visible hasta", comunicado.visible_hasta ? formatearFechaHora(comunicado.visible_hasta) : "Sin fecha de fin"],
    ["Aviso al celular", aviso],
    ["Creado por", comunicado.autor],
    ["Creado", formatearFechaHora(comunicado.fecha_creacion)],
  ];
  const puedeEditar = comunicado.editable && comunicado.estado !== "archivado";

  return (
    <PanelLateral
      titulo="Detalle del comunicado"
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar}>
            Cerrar
          </Boton>
          {puedeEditar && (
            <Boton tamano="compacto" onClick={() => onEditar(comunicado)}>
              Editar comunicado
            </Boton>
          )}
        </>
      }
    >
      <div className={estilos.detalle}>
        <article className={estilos.vista}>
          {comunicado.foto_url && <img className={estilos.imagen} src={comunicado.foto_url} alt="" />}
          <div className={estilos.contenido}>
            <div className={estilos.etiquetas}>
              <InsigniaComunicado estado={comunicado.estado} texto={comunicado.estado_texto} />
              <span className={estilos.tipo}>{comunicado.tipo_texto}</span>
            </div>
            <h3 className={estilos.titulo}>{comunicado.titulo}</h3>
            <p className={estilos.mensaje}>{comunicado.mensaje}</p>
          </div>
        </article>

        {!comunicado.editable && (
          <p className={estilos.nota}>Lo publicó la gerencia general para todas las sedes.</p>
        )}

        <dl className={estilos.datos}>
          {datos.map(([etiqueta, valor]) => (
            <div key={etiqueta}>
              <dt>{etiqueta}</dt>
              <dd>{valor}</dd>
            </div>
          ))}
        </dl>

        {conHistorial && (
          <Link className={estilos.enlaceHistorial} to={rutaHistorial(identificador)}>
            <IconoReloj tamano={16} />
            Ver su historial en la bitácora
          </Link>
        )}
      </div>
    </PanelLateral>
  );
}
