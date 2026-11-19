import { useEffect, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { IconoBuscar } from "@/componentes/ui/Iconos";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { FiltrosAtenciones, PaginaAtenciones } from "@/tipos/recepcion";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { hoyEnLima } from "@/utils/tiempo";
import { TablaAtenciones } from "./TablaAtenciones";
import estilos from "./PanelHistorialRecepcion.module.css";

interface Props {
  /** El administrador de la clínica elige las fechas; el recepcionista ve las de hoy. */
  conFechas: boolean;
  /** Cambia cuando se registra una atención: vuelve a pedir la página. */
  version: number;
}

const TAMANOS = [10, 20, 50] as const;
const VACIOS: FiltrosAtenciones = { dni: "", desde: "", hasta: "" };

/** Atenciones registradas de la clínica, con búsqueda por DNI y paginación. */
export function PanelHistorialRecepcion({ conFechas, version }: Props) {
  const [filtros, setFiltros] = useState<FiltrosAtenciones>(VACIOS);
  const [dni, setDni] = useState("");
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

  const hayFiltros = Boolean(filtros.dni || filtros.desde || filtros.hasta || dni);
  const hoy = hoyEnLima();

  return (
    <div className={estilos.panel}>
      <form
        className={estilos.filtros}
        role="search"
        aria-label="Filtrar el historial"
        onSubmit={(evento) => {
          evento.preventDefault();
          cambiar({ dni });
        }}
      >
        <label className={estilos.buscador}>
          <IconoBuscar />
          <span className="solo-lectores">DNI del socio</span>
          <input
            type="search"
            value={dni}
            inputMode="numeric"
            onChange={(evento) => {
              const valor = evento.target.value.replace(/\D/g, "").slice(0, 8);
              setDni(valor);
              if (!valor) cambiar({ dni: "" });
            }}
            placeholder="Buscar por DNI… (Enter)"
          />
        </label>
        {conFechas && (
          <>
            <label className={estilos.fecha}>
              <span>Desde</span>
              <input
                type="date"
                value={filtros.desde}
                max={filtros.hasta || hoy}
                onChange={(evento) => cambiar({ desde: evento.target.value })}
              />
            </label>
            <label className={estilos.fecha}>
              <span>Hasta</span>
              <input
                type="date"
                value={filtros.hasta}
                min={filtros.desde || undefined}
                max={hoy}
                onChange={(evento) => cambiar({ hasta: evento.target.value })}
              />
            </label>
          </>
        )}
        <button
          type="button"
          className={estilos.limpiar}
          disabled={!hayFiltros}
          onClick={() => {
            setDni("");
            cambiar(VACIOS);
          }}
        >
          Limpiar
        </button>
      </form>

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
