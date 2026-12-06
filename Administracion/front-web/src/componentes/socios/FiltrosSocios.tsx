import { useState, type FormEvent } from "react";
import { IconoBuscar, IconoCalendarioCheck, IconoPlanes, IconoSedes, IconoTendenciaSube, IconoUsuarioMas } from "@/componentes/ui/Iconos";
import { MenuFiltros, type CategoriaFiltro } from "@/componentes/ui/MenuFiltros";
import { FILTROS_VACIOS, OPCIONES_ASISTENCIA, OPCIONES_ESTADO } from "@/constantes/socios";
import { useAlDejarDeEscribir } from "@/hooks/useAlDejarDeEscribir";
import type { Plan } from "@/tipos/planes";
import type { Sede } from "@/tipos/sedes";
import type { FiltrosSocios as Filtros } from "@/tipos/socios";
import { hoyEnLima } from "@/utils/tiempo";
import estilos from "./FiltrosSocios.module.css";

interface Props {
  aplicados: Filtros;
  planes: readonly Plan[];
  /** Solo la administración general filtra por sede (un administrador de sede ve solo la suya). */
  sedes: readonly Sede[] | null;
  onAplicar: (filtros: Filtros) => void;
}

/** Búsqueda mientras se escribe (o con Enter) y el menú de filtros (varias opciones por categoría); el back filtra y pagina. */
export function FiltrosSocios({ aplicados, planes, sedes, onAplicar }: Props) {
  const [busqueda, setBusqueda] = useState(aplicados.busqueda);
  useAlDejarDeEscribir(busqueda, (texto) => {
    if (texto !== aplicados.busqueda) onAplicar({ ...aplicados, busqueda: texto });
  });
  const categorias: CategoriaFiltro<Filtros>[] = [
    {
      clave: "estado",
      etiqueta: "Estado",
      Icono: IconoCalendarioCheck,
      varias: true,
      opciones: OPCIONES_ESTADO,
    },
    {
      clave: "plan",
      etiqueta: "Tipo de plan",
      Icono: IconoPlanes,
      varias: true,
      opciones: planes.map((plan) => ({ valor: plan.identificador, texto: plan.nombre })),
    },
    {
      clave: "asistencia",
      etiqueta: "Asistencia",
      Icono: IconoTendenciaSube,
      varias: true,
      opciones: OPCIONES_ASISTENCIA,
    },
    ...(sedes
      ? [
          {
            clave: "sede",
            etiqueta: "Sede",
            Icono: IconoSedes,
            varias: true,
            opciones: sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre })),
          } satisfies CategoriaFiltro<Filtros>,
        ]
      : []),
    { clave: "alta_desde", hasta: "alta_hasta", tipo: "fechas", etiqueta: "Fecha de alta", Icono: IconoUsuarioMas, maximo: hoyEnLima() },
  ];

  function buscar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (busqueda.trim() !== aplicados.busqueda) onAplicar({ ...aplicados, busqueda: busqueda.trim() });
  }

  return (
    <form className={`${estilos.barra} anim-entrar-arriba`} onSubmit={buscar} role="search" aria-label="Filtrar socios">
      <label className={estilos.buscador}>
        <IconoBuscar />
        <span className="solo-lectores">Buscar socio</span>
        <input
          type="search"
          value={busqueda}
          onChange={(evento) => setBusqueda(evento.target.value)}
          placeholder="Buscar por nombre, DNI o correo…"
        />
      </label>
      <MenuFiltros
        etiqueta="Filtros de socios"
        categorias={categorias}
        valores={aplicados}
        onCambiar={(cambios) => onAplicar({ ...aplicados, ...cambios, busqueda: busqueda.trim() })}
        hayOtros={Boolean(busqueda || aplicados.busqueda)}
        onLimpiar={() => {
          setBusqueda("");
          onAplicar(FILTROS_VACIOS);
        }}
      />
    </form>
  );
}
