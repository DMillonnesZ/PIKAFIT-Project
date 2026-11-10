import { useEffect, useState } from "react";
import { Boton } from "@/componentes/ui/Boton";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { comunicadosServicio } from "@/servicios/comunicadosServicio";
import type { Comunicado, EventoComunicado } from "@/tipos/comunicados";
import { formatearFechaHora, formatearHace } from "@/utils/tiempo";
import { InsigniaComunicado } from "./InsigniaComunicado";
import estilos from "./DetalleComunicado.module.css";

interface Props {
  comunicado: Comunicado;
  /** Sube tras cada cambio: recarga el comunicado y su historial. */
  version: number;
  onEditar: (comunicado: Comunicado) => void;
  onCerrar: () => void;
}

/** Detalle: cómo lo verá el socio (imagen, título y mensaje), sus datos de publicación y el historial. */
export function DetalleComunicado({ comunicado: inicial, version, onEditar, onCerrar }: Props) {
  const [comunicado, setComunicado] = useState(inicial);
  const [eventos, setEventos] = useState<EventoComunicado[] | null>(null);
  const [falloHistorial, setFalloHistorial] = useState(false);
  const identificador = inicial.identificador;

  useEffect(() => {
    const control = new AbortController();
    comunicadosServicio
      .obtener(identificador, { signal: control.signal })
      .then(setComunicado)
      .catch(() => undefined); // se queda con el de la lista
    comunicadosServicio
      .historial(identificador, { signal: control.signal })
      .then((lista) => {
        setEventos(lista);
        setFalloHistorial(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFalloHistorial(true);
      });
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
          <p className={estilos.nota}>Lo publicó la administración general para todas las sedes.</p>
        )}

        <dl className={estilos.datos}>
          {datos.map(([etiqueta, valor]) => (
            <div key={etiqueta}>
              <dt>{etiqueta}</dt>
              <dd>{valor}</dd>
            </div>
          ))}
        </dl>

        <section className={estilos.bloque} aria-labelledby="titulo-historial-comunicado">
          <h4 id="titulo-historial-comunicado" className={estilos.subtitulo}>
            Historial
          </h4>
          {falloHistorial ? (
            <p className={estilos.vacio}>No se pudo cargar el historial. Inténtalo más tarde.</p>
          ) : !eventos ? (
            <p className={estilos.vacio}>Cargando el historial…</p>
          ) : eventos.length === 0 ? (
            <p className={estilos.vacio}>Aún no hay cambios registrados.</p>
          ) : (
            <ol className={estilos.historial}>
              {eventos.map((evento, i) => (
                <li key={`${evento.fecha}-${i}`}>
                  <span className={estilos.marca} aria-hidden="true" />
                  <div>
                    <p className={estilos.accion}>{evento.accion}</p>
                    <p className={estilos.meta}>
                      {evento.responsable} · <time dateTime={evento.fecha}>{formatearHace(evento.fecha)}</time>
                    </p>
                  </div>
                </li>
              ))}
            </ol>
          )}
        </section>
      </div>
    </PanelLateral>
  );
}
