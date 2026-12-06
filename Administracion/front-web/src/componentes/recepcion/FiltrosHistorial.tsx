import { useState } from "react";
import { IconoBuscar, IconoCalendarioCheck } from "@/componentes/ui/Iconos";
import { MenuFiltros } from "@/componentes/ui/MenuFiltros";
import { SIN_FILTROS } from "@/constantes/recepcion";
import { useAlDejarDeEscribir } from "@/hooks/useAlDejarDeEscribir";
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

/** Búsqueda por DNI mientras se escribe y, para el administrador, el rango de fechas en el menú de filtros; "Limpiar" quita todo. */
export function FiltrosHistorial({ filtros, conFechas, etiqueta, onCambiar }: Props) {
  const [dni, setDni] = useState(filtros.dni);
  useAlDejarDeEscribir(dni, (texto) => {
    if (texto !== filtros.dni) onCambiar({ dni: texto });
  });
  const hoy = hoyEnLima();

  function limpiar() {
    setDni("");
    onCambiar(SIN_FILTROS);
  }

  return (
    <form
      className={estilos.filtros}
      role="search"
      aria-label={etiqueta}
      onSubmit={(evento) => {
        evento.preventDefault();
        if (dni !== filtros.dni) onCambiar({ dni });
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
            setDni(evento.target.value.replace(/\D/g, "").slice(0, 8));
          }}
          placeholder="Buscar por DNI…"
        />
      </label>
      {conFechas ? (
        <MenuFiltros
          etiqueta={`Filtros: ${etiqueta.toLowerCase()}`}
          valores={filtros}
          onCambiar={onCambiar}
          categorias={[
            { clave: "desde", hasta: "hasta", tipo: "fechas", etiqueta: "Fechas", Icono: IconoCalendarioCheck, maximo: hoy },
          ]}
          hayOtros={Boolean(filtros.dni || dni)}
          onLimpiar={limpiar}
        />
      ) : (
        // El recepcionista ve solo hoy: no hay menú de filtros, solo la búsqueda
        <button type="button" className={estilos.limpiar} disabled={!filtros.dni && !dni} onClick={limpiar}>
          Limpiar
        </button>
      )}
    </form>
  );
}
