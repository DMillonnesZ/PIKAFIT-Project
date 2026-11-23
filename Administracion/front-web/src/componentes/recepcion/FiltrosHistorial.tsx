import { useState } from "react";
import { IconoBuscar } from "@/componentes/ui/Iconos";
import { SIN_FILTROS } from "@/constantes/recepcion";
import type { FiltrosAtenciones } from "@/tipos/recepcion";
import { hoyEnLima } from "@/utils/tiempo";
import estilos from "./FiltrosHistorial.module.css";

interface Props {
  filtros: FiltrosAtenciones;
  /** El administrador de la clínica elige las fechas; el recepcionista ve las de hoy. */
  conFechas: boolean;
  etiqueta: string;
  onCambiar: (cambios: Partial<FiltrosAtenciones>) => void;
}

/** Búsqueda por DNI (con Enter) y, para el administrador, el rango de fechas; "Limpiar" quita todo. */
export function FiltrosHistorial({ filtros, conFechas, etiqueta, onCambiar }: Props) {
  const [dni, setDni] = useState(filtros.dni);
  const hayFiltros = Boolean(filtros.dni || filtros.desde || filtros.hasta || dni);
  const hoy = hoyEnLima();

  return (
    <form
      className={estilos.filtros}
      role="search"
      aria-label={etiqueta}
      onSubmit={(evento) => {
        evento.preventDefault();
        onCambiar({ dni });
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
            if (!valor) onCambiar({ dni: "" });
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
              onChange={(evento) => onCambiar({ desde: evento.target.value })}
            />
          </label>
          <label className={estilos.fecha}>
            <span>Hasta</span>
            <input
              type="date"
              value={filtros.hasta}
              min={filtros.desde || undefined}
              max={hoy}
              onChange={(evento) => onCambiar({ hasta: evento.target.value })}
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
          onCambiar(SIN_FILTROS);
        }}
      >
        Limpiar
      </button>
    </form>
  );
}
