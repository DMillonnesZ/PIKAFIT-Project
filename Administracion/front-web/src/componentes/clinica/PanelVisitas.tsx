import { useEffect, useState } from "react";
import { TablaAtenciones } from "@/componentes/recepcion/TablaAtenciones";
import { Alerta } from "@/componentes/ui/Alerta";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import type { VisitasSocio } from "@/tipos/panelClinica";
import type { FiltrosAtenciones, SocioDeAtencion } from "@/tipos/recepcion";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearDia } from "@/utils/tiempo";

interface Props {
  socio: SocioDeAtencion;
  /** Las mismas fechas de la lista: se ven las visitas de ese rango. */
  filtros: FiltrosAtenciones;
  onCerrar: () => void;
}

const TAMANOS = [10, 20, 50] as const;

function rango({ desde, hasta }: FiltrosAtenciones): string {
  if (desde && hasta) return `del ${formatearDia(desde)} al ${formatearDia(hasta)}`;
  if (desde) return `desde el ${formatearDia(desde)}`;
  if (hasta) return `hasta el ${formatearDia(hasta)}`;
  return "de todas las fechas";
}

/** Visitas de un socio a la clínica: cuándo escaneó el QR y quién lo generó. */
export function PanelVisitas({ socio, filtros, onCerrar }: Props) {
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS[0]);
  const [datos, setDatos] = useState<VisitasSocio | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);

  useEffect(() => {
    const control = new AbortController();
    recepcionServicio
      .visitas(socio.identificador, filtros, pagina, porPagina, { signal: control.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setError(null);
      })
      .catch((fallo: unknown) => {
        if (!esCancelacion(fallo)) setError(ErrorApi.desde(fallo));
      });
    return () => control.abort();
  }, [socio.identificador, filtros, pagina, porPagina]);

  return (
    <PanelLateral
      titulo={socio.nombre_completo}
      descripcion={`DNI ${socio.dni} · Visitas ${rango(filtros)}`}
      onCerrar={onCerrar}
    >
      {error ? (
        <Alerta>{mensajeParaMostrar(error)}</Alerta>
      ) : (
        <TablaAtenciones
          filas={datos?.resultados ?? []}
          conSocio={false}
          cargando={!datos || datos.pagina !== pagina || datos.por_pagina !== porPagina}
          vacio="No tiene visitas en estas fechas."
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
          singular="visita"
          plural="visitas"
          onCambiarPagina={setPagina}
          onCambiarPorPagina={(tamano) => {
            setPorPagina(tamano);
            setPagina(1);
          }}
        />
      )}
    </PanelLateral>
  );
}
