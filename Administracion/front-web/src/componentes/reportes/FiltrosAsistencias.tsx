import { useEffect, useState } from "react";
import { FILTROS_ASISTENCIAS_VACIOS } from "@/constantes/reportes";
import { OPCIONES_ESTADO } from "@/constantes/socios";
import { planesServicio } from "@/servicios/planesServicio";
import type { Plan } from "@/tipos/planes";
import type { FiltrosAsistencias as Filtros } from "@/tipos/reportes";
import estilos from "./FiltrosAsistencias.module.css";

interface Props {
  /** Los que ya se aplicaron (los que usa el reporte). */
  aplicados: Filtros;
  onAplicar: (filtros: Filtros) => void;
}

/** Plan y estado de la membresía para la pestaña Asistencias; se aplican con el botón, no al elegir. */
export function FiltrosAsistencias({ aplicados, onAplicar }: Props) {
  const [borrador, setBorrador] = useState<Filtros>(aplicados);
  const [planes, setPlanes] = useState<Plan[]>([]);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .listar({}, { signal: control.signal })
      .then(setPlanes)
      .catch(() => setPlanes([]));
    return () => control.abort();
  }, []);

  const hayFiltros = Boolean(aplicados.plan || aplicados.estado || borrador.plan || borrador.estado);
  const sinCambios = borrador.plan === aplicados.plan && borrador.estado === aplicados.estado;

  return (
    <form
      className={estilos.barra}
      onSubmit={(evento) => {
        evento.preventDefault();
        onAplicar(borrador);
      }}
    >
      <label className={estilos.campo}>
        <span className={estilos.etiqueta}>Plan</span>
        <select value={borrador.plan} onChange={(evento) => setBorrador({ ...borrador, plan: evento.target.value })}>
          <option value="">Todos los planes</option>
          {planes.map((plan) => (
            <option key={plan.identificador} value={plan.identificador}>
              {plan.nombre}
            </option>
          ))}
        </select>
      </label>
      <label className={estilos.campo}>
        <span className={estilos.etiqueta}>Estado de la membresía</span>
        <select value={borrador.estado} onChange={(evento) => setBorrador({ ...borrador, estado: evento.target.value })}>
          <option value="">Todos los estados</option>
          {OPCIONES_ESTADO.map((opcion) => (
            <option key={opcion.valor} value={opcion.valor}>
              {opcion.texto}
            </option>
          ))}
        </select>
      </label>
      <div className={estilos.acciones}>
        <button type="submit" className={estilos.aplicar} disabled={sinCambios}>
          Aplicar filtros
        </button>
        <button
          type="button"
          className={estilos.limpiar}
          disabled={!hayFiltros}
          onClick={() => {
            setBorrador(FILTROS_ASISTENCIAS_VACIOS);
            onAplicar(FILTROS_ASISTENCIAS_VACIOS);
          }}
        >
          Limpiar
        </button>
      </div>
    </form>
  );
}
