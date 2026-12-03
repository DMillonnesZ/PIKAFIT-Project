import { useEffect, useState } from "react";
import { Bloque } from "@/componentes/inicio/Bloque";
import { IconoDescargar } from "@/componentes/ui/Iconos";
import { LogoArchivo } from "@/componentes/ui/LogoArchivo";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Paginacion } from "@/componentes/ui/Paginacion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { reportesServicio } from "@/servicios/reportesServicio";
import type { PaginaDescargas, ReporteGenerado } from "@/tipos/reportes";
import { formatearFechaHora } from "@/utils/tiempo";
import estilos from "./ReportesRecientes.module.css";

interface Props {
  /** Sube tras cada descarga nueva: recarga la lista. */
  version: number;
  onDescargar: (reporte: ReporteGenerado) => void;
  retraso?: number;
}

const EN_LA_PAGINA = 5;
const EN_EL_PANEL = 10;

function Filas({ reportes, onDescargar }: { reportes: readonly ReporteGenerado[]; onDescargar: Props["onDescargar"] }) {
  return (
    <ul className={estilos.lista}>
      {reportes.map((reporte) => (
        <li key={reporte.identificador} className={estilos.fila}>
          <span className={`${estilos.formato} ${reporte.formato === "pdf" ? estilos.pdf : ""}`}>
            <LogoArchivo tipo={reporte.formato === "pdf" ? "pdf" : "excel"} tamano={22} />
            {reporte.formato_texto}
          </span>
          <span className={estilos.texto}>
            <strong>{reporte.nombre}</strong>
            <small>
              {reporte.rango_texto} · {reporte.sede}
            </small>
          </span>
          <span className={estilos.tipo}>{reporte.tipo_texto}</span>
          <span className={estilos.generado}>
            {formatearFechaHora(reporte.fecha)}
            <small>{reporte.generado_por}</small>
          </span>
          <button
            type="button"
            className={estilos.bajar}
            aria-label={`Descargar ${reporte.nombre} en ${reporte.formato_texto}`}
            title={`Descargar (${reporte.tamano_texto})`}
            onClick={() => onDescargar(reporte)}
          >
            <IconoDescargar tamano={16} />
          </button>
        </li>
      ))}
    </ul>
  );
}

/** "Reportes recientes": los últimos generados con su botón para volver a bajarlos; "Ver todos" abre la lista. */
export function ReportesRecientes({ version, onDescargar, retraso = 0 }: Props) {
  const [recientes, setRecientes] = useState<PaginaDescargas | null>(null);
  const [fallo, setFallo] = useState(false);
  const [panel, setPanel] = useState(false);
  const [pagina, setPagina] = useState(1);
  const [todos, setTodos] = useState<PaginaDescargas | null>(null);

  useEffect(() => {
    const control = new AbortController();
    reportesServicio
      .descargas(1, EN_LA_PAGINA, { signal: control.signal })
      .then((datos) => {
        setRecientes(datos);
        setFallo(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [version]);

  useEffect(() => {
    if (!panel) return;
    const control = new AbortController();
    reportesServicio
      .descargas(pagina, EN_EL_PANEL, { signal: control.signal })
      .then(setTodos)
      .catch(() => undefined);
    return () => control.abort();
  }, [panel, pagina, version]);

  return (
    <>
      <Bloque
        titulo="Reportes recientes"
        retraso={retraso}
        accion={
          recientes && recientes.total > EN_LA_PAGINA ? (
            <button type="button" className={estilos.verTodos} onClick={() => setPanel(true)}>
              Ver todos →
            </button>
          ) : undefined
        }
      >
        {fallo ? (
          <p className={estilos.vacio}>No se pudo cargar la lista.</p>
        ) : !recientes ? (
          <p className={estilos.vacio}>Cargando…</p>
        ) : recientes.total === 0 ? (
          <p className={estilos.vacio}>Aquí aparecerán los reportes que descargues, para volver a bajarlos.</p>
        ) : (
          <Filas reportes={recientes.resultados} onDescargar={onDescargar} />
        )}
      </Bloque>

      {panel && (
        <PanelLateral titulo="Reportes generados" onCerrar={() => setPanel(false)}>
          {todos ? (
            <div className={estilos.panel}>
              <Filas reportes={todos.resultados} onDescargar={onDescargar} />
              <Paginacion pagina={todos.pagina} paginas={todos.paginas} onCambiar={setPagina} />
            </div>
          ) : (
            <p className={estilos.vacio}>Cargando…</p>
          )}
        </PanelLateral>
      )}
    </>
  );
}
