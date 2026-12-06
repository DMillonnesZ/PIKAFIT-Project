import { useEffect, useState } from "react";
import { IconoCalendarioCheck, IconoPlanes } from "@/componentes/ui/Iconos";
import { MenuFiltros } from "@/componentes/ui/MenuFiltros";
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

/** Planes y estados de la membresía para la pestaña Asistencias: se aplican al marcarlos en el menú de filtros. */
export function FiltrosAsistencias({ aplicados, onAplicar }: Props) {
  const [planes, setPlanes] = useState<Plan[]>([]);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .listar({}, { signal: control.signal })
      .then(setPlanes)
      .catch(() => setPlanes([]));
    return () => control.abort();
  }, []);


  return (
    <div className={estilos.barra}>
      <MenuFiltros
        etiqueta="Filtros de asistencias"
        valores={aplicados}
        onCambiar={(cambios) => onAplicar({ ...aplicados, ...cambios })}
        categorias={[
          {
            clave: "plan",
            etiqueta: "Plan",
            Icono: IconoPlanes,
            varias: true,
            opciones: planes.map((plan) => ({ valor: plan.identificador, texto: plan.nombre })),
          },
          {
            clave: "estado",
            etiqueta: "Estado de la membresía",
            Icono: IconoCalendarioCheck,
            varias: true,
            opciones: OPCIONES_ESTADO,
          },
        ]}
        onLimpiar={() => onAplicar(FILTROS_ASISTENCIAS_VACIOS)}
      />
    </div>
  );
}
