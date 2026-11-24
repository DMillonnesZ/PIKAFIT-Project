import { useEffect, useState } from "react";
import { PanelVisitas } from "@/componentes/clinica/PanelVisitas";
import { TablaSociosAtendidos } from "@/componentes/clinica/TablaSociosAtendidos";
import { FiltrosHistorial } from "@/componentes/recepcion/FiltrosHistorial";
import { Alerta } from "@/componentes/ui/Alerta";
import { IconoUsuarioReloj } from "@/componentes/ui/Iconos";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { SIN_FILTROS } from "@/constantes/recepcion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import type { PaginaSociosAtendidos } from "@/tipos/panelClinica";
import type { FiltrosAtenciones, SocioDeAtencion } from "@/tipos/recepcion";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./SociosAtendidos.module.css";

const TAMANOS = [10, 20, 50] as const;

/**
 * Socios atendidos en la clínica (solo su administrador): cuántas veces vino cada uno y su última visita, con
 * búsqueda por DNI y rango de fechas. Al abrir un socio se ven sus visitas y quién generó cada QR.
 */
export function SociosAtendidos() {
  const [filtros, setFiltros] = useState<FiltrosAtenciones>(SIN_FILTROS);
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS[1]);
  const [datos, setDatos] = useState<PaginaSociosAtendidos | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [cargada, setCargada] = useState("");
  const [reintento, setReintento] = useState(0);
  const [abierto, setAbierto] = useState<SocioDeAtencion | null>(null);

  const consulta = JSON.stringify([filtros, pagina, porPagina, reintento]);

  useEffect(() => {
    const control = new AbortController();
    const actual = JSON.stringify([filtros, pagina, porPagina, reintento]);
    recepcionServicio
      .sociosAtendidos(filtros, pagina, porPagina, { signal: control.signal })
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

  function cambiar(cambios: Partial<FiltrosAtenciones>) {
    setPagina(1);
    setFiltros((actual) => ({ ...actual, ...cambios }));
  }

  const hayFiltros = Boolean(filtros.dni || filtros.desde || filtros.hasta);

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <h1 className={estilos.titulo}>
          <IconoUsuarioReloj tamano={30} />
          Socios atendidos
        </h1>
        <p className={estilos.subtitulo}>Quiénes se atendieron en tu clínica, cuántas veces y cuándo fue su última visita.</p>
      </header>

      <FiltrosHistorial filtros={filtros} conFechas etiqueta="Filtrar los socios atendidos" onCambiar={cambiar} />

      <section className={`${estilos.tarjeta} anim-entrar-arriba`}>
        <header className={estilos.cabeceraTarjeta}>
          <h2 className={estilos.tituloTarjeta}>Historial por socio</h2>
          {datos && (
            <span className={estilos.chip}>
              {datos.total} {datos.total === 1 ? "socio" : "socios"}
            </span>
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
          <TablaSociosAtendidos
            filas={datos?.resultados ?? []}
            cargando={cargada !== consulta}
            vacio={hayFiltros ? "Ningún socio coincide con los filtros." : "Aún no hay socios atendidos en tu clínica."}
            onVerVisitas={(fila) => setAbierto(fila.socio)}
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
            singular="socio"
            plural="socios"
            onCambiarPagina={setPagina}
            onCambiarPorPagina={(tamano) => {
              setPorPagina(tamano);
              setPagina(1);
            }}
          />
        )}
      </section>

      {abierto && <PanelVisitas socio={abierto} filtros={filtros} onCerrar={() => setAbierto(null)} />}
    </section>
  );
}
