import { useEffect, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { IconoBuscar, IconoRenovar, IconoSedes } from "@/componentes/ui/Iconos";
import { MenuFiltros, type CategoriaFiltro } from "@/componentes/ui/MenuFiltros";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { FILTROS_HISTORIAL_VACIOS, OPCIONES_TIPO, TAMANOS_HISTORIAL } from "@/constantes/asistencias";
import { useAlDejarDeEscribir } from "@/hooks/useAlDejarDeEscribir";
import { asistenciasServicio } from "@/servicios/asistenciasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { FiltrosMovimientos, PaginaMovimientos } from "@/tipos/asistencias";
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

  // Busca mientras se escribe (Enter lo aplica al instante)
  useAlDejarDeEscribir(busqueda, (texto) => {
    if (texto !== filtros.busqueda) cambiar({ busqueda: texto });
  });

  const hayFiltros = Boolean(filtros.busqueda || filtros.tipo || filtros.sede || busqueda);

  return (
    <div className={estilos.panel}>
      <form
        className={estilos.filtros}
        role="search"
        aria-label="Filtrar el historial"
        onSubmit={(evento) => {
          evento.preventDefault();
          if (busqueda.trim() !== filtros.busqueda) cambiar({ busqueda: busqueda.trim() });
        }}
      >
        <label className={estilos.buscador}>
          <IconoBuscar />
          <span className="solo-lectores">Buscar socio</span>
          <input
            type="search"
            value={busqueda}
            onChange={(evento) => setBusqueda(evento.target.value)}
            placeholder="Buscar por nombre o DNI…"
          />
        </label>
        <MenuFiltros
          etiqueta="Filtros del historial"
          valores={filtros}
          onCambiar={cambiar}
          categorias={[
            {
              clave: "tipo",
              etiqueta: "Tipo",
              Icono: IconoRenovar,
              opciones: [{ valor: "", texto: "Ingresos y salidas" }, ...OPCIONES_TIPO],
            },
            ...(sedes
              ? [
                  {
                    clave: "sede",
                    etiqueta: "Sede",
                    Icono: IconoSedes,
                    varias: true,
                    opciones: sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre })),
                  } satisfies CategoriaFiltro<FiltrosMovimientos>,
                ]
              : []),
          ]}
          hayOtros={Boolean(filtros.busqueda || busqueda)}
          onLimpiar={() => {
            setBusqueda("");
            cambiar({ ...FILTROS_HISTORIAL_VACIOS, rango: filtros.rango });
          }}
        />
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
            porPagina={porPagina}
            tamanos={TAMANOS_HISTORIAL}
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
