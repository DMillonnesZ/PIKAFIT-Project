import { useEffect, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { SIN_FILTROS } from "@/constantes/recepcion";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { FiltrosAtenciones, PaginaAtenciones } from "@/tipos/recepcion";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { FiltrosHistorial } from "./FiltrosHistorial";
import { TablaAtenciones } from "./TablaAtenciones";
import estilos from "./PanelHistorialRecepcion.module.css";

interface Props {
  /** El administrador de la clínica elige las fechas; el recepcionista ve las de hoy. */
  conFechas: boolean;
  /** Cambia cuando se registra una atención: vuelve a pedir la página. */
  version: number;
}

const TAMANOS = [10, 20, 50] as const;

/** Atenciones registradas de la clínica, con búsqueda por DNI y paginación. */
export function PanelHistorialRecepcion({ conFechas, version }: Props) {
  const [filtros, setFiltros] = useState<FiltrosAtenciones>(SIN_FILTROS);
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS[0]);
  const [datos, setDatos] = useState<PaginaAtenciones | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [cargada, setCargada] = useState("");
  const [reintento, setReintento] = useState(0);

  const consulta = JSON.stringify([filtros, pagina, porPagina, reintento, version]);

  useEffect(() => {
    const control = new AbortController();
    const actual = JSON.stringify([filtros, pagina, porPagina, reintento, version]);
    recepcionServicio
      .historial(filtros, pagina, porPagina, { signal: control.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setError(null);
        setCargada(actual);
      })
      .catch((fallo: unknown) => {
        if (esCancelacion(fallo)) return;
        setError(ErrorApi.desde(fallo));
        setCargada(actual);
      });
    return () => control.abort();
  }, [filtros, pagina, porPagina, reintento, version]);

  function cambiar(cambios: Partial<FiltrosAtenciones>) {
    setPagina(1);
    setFiltros((actual) => ({ ...actual, ...cambios }));
  }

  const hayFiltros = Boolean(filtros.dni || filtros.desde || filtros.hasta);

  return (
    <div className={estilos.panel}>
      <FiltrosHistorial filtros={filtros} conFechas={conFechas} etiqueta="Filtrar el historial" onCambiar={cambiar} />

      <section className={estilos.tarjeta}>
        <header className={estilos.cabecera}>
          <h2 className={estilos.titulo}>Atenciones registradas</h2>
          <p className={estilos.ayuda}>
            {conFechas ? "Todas las fechas, o el rango que elijas." : "Las de hoy en tu clínica."}
          </p>
        </header>
        {error ? (
          <Alerta>
            {mensajeParaMostrar(error)}{" "}
            <button type="button" className={estilos.reintentar} onClick={() => setReintento((valor) => valor + 1)}>
              Reintentar
            </button>
          </Alerta>
        ) : (
          <TablaAtenciones
            filas={datos?.resultados ?? []}
            completa
            cargando={cargada !== consulta}
            vacio={hayFiltros ? "Ninguna atención coincide con los filtros." : "Aún no hay atenciones registradas."}
          />
        )}
        {datos && datos.total > 0 && (
          <PiePaginacion
            pagina={datos.pagina}
            paginas={datos.paginas}
            total={datos.total}
            desde={datos.desde}
            hasta={datos.hasta}
            porPagina={porPagina}
            tamanos={TAMANOS}
            singular="atención"
            plural="atenciones"
            onCambiarPagina={setPagina}
            onCambiarPorPagina={(tamano) => {
              setPorPagina(tamano);
              setPagina(1);
            }}
          />
        )}
      </section>
    </div>
  );
}
