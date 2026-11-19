import { useEffect, useState } from "react";
import { asistenciasServicio } from "@/servicios/asistenciasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import type { Asistencia } from "@/tipos/asistencias";
import { formatearFechaHora, horaDe } from "@/utils/tiempo";
import estilos from "./DetalleSocio.module.css";

interface Props {
  identificador: string;
  /** "Vino hoy", "Vino hace 5 días"…: lo arma el back. */
  detalle: string;
  sinAsistir: boolean;
}

const POR_PAGINA = 10;

/** Asistencias del socio, de la más reciente a la más antigua; "Ver más" trae la página siguiente. */
export function HistorialAsistencias({ identificador, detalle, sinAsistir }: Props) {
  const [filas, setFilas] = useState<Asistencia[]>([]);
  const [total, setTotal] = useState(0);
  const [pagina, setPagina] = useState(1);
  const [paginas, setPaginas] = useState(1);
  const [cargando, setCargando] = useState(true);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    asistenciasServicio
      .deSocio(identificador, pagina, POR_PAGINA, { signal: control.signal })
      .then((respuesta) => {
        setFilas((anteriores) => (pagina === 1 ? respuesta.resultados : [...anteriores, ...respuesta.resultados]));
        setTotal(respuesta.total);
        setPaginas(respuesta.paginas);
        setFallo(false);
        setCargando(false);
      })
      .catch((error: unknown) => {
        if (esCancelacion(error)) return;
        setFallo(true);
        setCargando(false);
      });
    return () => control.abort();
  }, [identificador, pagina]);

  return (
    <section className={estilos.bloque}>
      <h4>Asistencias</h4>
      <p className={`${estilos.resumenAsistencia} ${sinAsistir ? estilos.sinAsistir : ""}`}>
        {detalle}
        {total > 0 && <span> · {total} {total === 1 ? "registrada" : "registradas"}</span>}
      </p>
      {fallo && <p className={estilos.vacio}>No se pudieron cargar las asistencias.</p>}
      {!fallo && cargando && filas.length === 0 && <p className={estilos.vacio}>Cargando…</p>}
      {filas.length > 0 && (
        <ol className={estilos.asistencias}>
          {filas.map((asistencia, i) => (
            <li key={`${asistencia.fecha}-${i}`}>
              <span>
                {formatearFechaHora(asistencia.fecha)}
                {asistencia.salida ? ` – ${horaDe(asistencia.salida)}` : ""}
              </span>
              <small>{asistencia.sede?.nombre ?? "Sin sede"}</small>
            </li>
          ))}
        </ol>
      )}
      {pagina < paginas && (
        <button
          type="button"
          className={estilos.verMas}
          disabled={cargando}
          onClick={() => {
            setCargando(true);
            setPagina((actual) => actual + 1);
          }}
        >
          {cargando ? "Cargando…" : "Ver más"}
        </button>
      )}
    </section>
  );
}
