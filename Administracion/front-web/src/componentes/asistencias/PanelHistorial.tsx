import { useEffect, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { IconoBuscar } from "@/componentes/ui/Iconos";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { FILTROS_HISTORIAL_VACIOS, OPCIONES_TIPO, TAMANOS_HISTORIAL } from "@/constantes/asistencias";
import { asistenciasServicio } from "@/servicios/asistenciasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { FiltrosMovimientos, PaginaMovimientos, TipoMovimiento } from "@/tipos/asistencias";
import type { Sede } from "@/tipos/sedes";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { TablaMovimientos } from "./TablaMovimientos";
import estilos from "./PanelHistorial.module.css";

interface Props {
  filtros: FiltrosMovimientos;
  /** Solo la administración general filtra por sede. */
  sedes: readonly Sede[] | null;
  onCambiar: (filtros: FiltrosMovimientos) => void;
}

/** Historial de ingresos y salidas: búsqueda, tipo y sede, con el rango que se elige arriba. */
export function PanelHistorial({ filtros, sedes, onCambiar }: Props) {
  const [busqueda, setBusqueda] = useState(filtros.busqueda);
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS_HISTORIAL[0]);
  const [datos, setDatos] = useState<PaginaMovimientos | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [cargada, setCargada] = useState("");
  const [reintento, setReintento] = useState(0);

  const consulta = JSON.stringify([filtros, pagina, porPagina, reintento]);
  const cargando = cargada !== consulta;

  useEffect(() => {
    const control = new AbortController();
    const actual = JSON.stringify([filtros, pagina, porPagina, reintento]);
    asistenciasServicio
      .movimientos(filtros, pagina, porPagina, { signal: control.signal })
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
  }, [filtros, pagina, porPagina, reintento]);

  function cambiar(cambios: Partial<FiltrosMovimientos>) {
    setPagina(1);
    onCambiar({ ...filtros, ...cambios });
  }

  const hayFiltros = Boolean(filtros.busqueda || filtros.tipo || filtros.sede || busqueda);

  return (
    <div className={estilos.panel}>
      <form
        className={estilos.filtros}
        role="search"
        aria-label="Filtrar el historial"
        onSubmit={(evento) => {
          evento.preventDefault();
          cambiar({ busqueda: busqueda.trim() });
        }}
      >
        <label className={estilos.buscador}>
          <IconoBuscar />
          <span className="solo-lectores">Buscar socio</span>
          <input
            type="search"
            value={busqueda}
            onChange={(evento) => {
              setBusqueda(evento.target.value);
              if (!evento.target.value) cambiar({ busqueda: "" }); // al borrar con la "x"
            }}
            placeholder="Buscar por nombre o DNI… (Enter)"
          />
        </label>
        <label className={estilos.selector}>
          <span className="solo-lectores">Tipo</span>
          <select value={filtros.tipo} onChange={(evento) => cambiar({ tipo: evento.target.value as TipoMovimiento | "" })}>
            <option value="">Ingresos y salidas</option>
            {OPCIONES_TIPO.map((opcion) => (
              <option key={opcion.valor} value={opcion.valor}>
                {opcion.texto}
              </option>
            ))}
          </select>
        </label>
        {sedes && (
          <label className={estilos.selector}>
            <span className="solo-lectores">Sede</span>
            <select value={filtros.sede} onChange={(evento) => cambiar({ sede: evento.target.value })}>
              <option value="">Todas las sedes</option>
              {sedes.map((sede) => (
                <option key={sede.identificador} value={sede.identificador}>
                  {sede.nombre}
                </option>
              ))}
            </select>
          </label>
        )}
        <button
          type="button"
          className={estilos.limpiar}
          disabled={!hayFiltros}
          onClick={() => {
            setBusqueda("");
            cambiar({ ...FILTROS_HISTORIAL_VACIOS, rango: filtros.rango });
          }}
        >
          Limpiar
        </button>
      </form>

      <section className={estilos.tarjeta}>
        <header className={estilos.cabecera}>
          <div>
            <h2 className={estilos.titulo}>Historial de asistencias</h2>
            <p className={estilos.rango}>{datos?.rango.texto ?? "—"}</p>
          </div>
          {datos && (
            <div className={estilos.totales}>
              <span className={estilos.ingresos}>
                <strong>{datos.ingresos}</strong> {datos.ingresos === 1 ? "ingreso" : "ingresos"}
              </span>
              <span className={estilos.salidas}>
                <strong>{datos.salidas}</strong> {datos.salidas === 1 ? "salida" : "salidas"}
              </span>
            </div>
          )}
        </header>

        {error ? (
          <Alerta>
            {mensajeParaMostrar(error)}{" "}
            <button type="button" className={estilos.reintentar} onClick={() => setReintento((valor) => valor + 1)}>
              Reintentar
            </button>
          </Alerta>
        ) : (
          <TablaMovimientos
            filas={datos?.resultados ?? []}
            completa
            cargando={cargando}
            vacio={hayFiltros ? "Ningún registro coincide con los filtros." : "No hay ingresos ni salidas en este rango."}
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
            tamanos={TAMANOS_HISTORIAL}
            singular="registro"
            plural="registros"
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
