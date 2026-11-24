import { useState, type FormEvent } from "react";
import { CampoFecha, CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { Boton } from "@/componentes/ui/Boton";
import { IconoBuscar } from "@/componentes/ui/Iconos";
import { FILTROS_VACIOS, OPCIONES_ASISTENCIA, OPCIONES_ESTADO } from "@/constantes/socios";
import type { Plan } from "@/tipos/planes";
import type { Sede } from "@/tipos/sedes";
import type { EstadoSocio, FiltrosSocios as Filtros } from "@/tipos/socios";
import { hoyEnLima } from "@/utils/tiempo";
import estilos from "./FiltrosSocios.module.css";

interface Props {
  aplicados: Filtros;
  planes: readonly Plan[];
  /** Solo la administración general filtra por sede (un administrador de sede ve solo la suya). */
  sedes: readonly Sede[] | null;
  onAplicar: (filtros: Filtros) => void;
}

/** Barra de filtros: se aplican con el botón (o Enter); el back filtra, busca y pagina. */
export function FiltrosSocios({ aplicados, planes, sedes, onAplicar }: Props) {
  const [borrador, setBorrador] = useState<Filtros>(aplicados);
  const cambiar = (cambios: Partial<Filtros>) => setBorrador((actual) => ({ ...actual, ...cambios }));
  const hayFiltros = Object.values(aplicados).some(Boolean) || Object.values(borrador).some(Boolean);

  function aplicar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    onAplicar({ ...borrador, busqueda: borrador.busqueda.trim() });
  }

  return (
    <form
      className={`${estilos.barra} anim-entrar-arriba`}
      onSubmit={aplicar}
      role="search"
      aria-label="Filtrar socios"
    >
      <div className={estilos.campos}>
        <CampoSeleccion
          etiqueta="Estado"
          valor={borrador.estado}
          onCambiar={(estado) => cambiar({ estado: estado as EstadoSocio | "" })}
          opciones={OPCIONES_ESTADO}
          vacio="Todos"
        />
        <CampoSeleccion
          etiqueta="Tipo de plan"
          valor={borrador.plan}
          onCambiar={(plan) => cambiar({ plan })}
          opciones={planes.map((plan) => ({ valor: plan.identificador, texto: plan.nombre }))}
          vacio="Todos"
        />
        <CampoSeleccion
          etiqueta="Asistencia"
          valor={borrador.asistencia}
          onCambiar={(asistencia) => cambiar({ asistencia: asistencia === "sin_asistir" ? "sin_asistir" : "" })}
          opciones={OPCIONES_ASISTENCIA}
          vacio="Todos"
        />
        {sedes && (
          <CampoSeleccion
            etiqueta="Sede"
            valor={borrador.sede}
            onCambiar={(sede) => cambiar({ sede })}
            opciones={sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre }))}
            vacio="Todas"
          />
        )}
        <fieldset className={estilos.rango}>
          <legend className="solo-lectores">Fecha de alta</legend>
          <CampoFecha
            etiqueta="Alta desde"
            valor={borrador.alta_desde}
            maximo={borrador.alta_hasta || hoyEnLima()}
            onCambiar={(alta_desde) => cambiar({ alta_desde })}
          />
          <CampoFecha
            etiqueta="Alta hasta"
            valor={borrador.alta_hasta}
            minimo={borrador.alta_desde || undefined}
            maximo={hoyEnLima()}
            onCambiar={(alta_hasta) => cambiar({ alta_hasta })}
          />
        </fieldset>
      </div>
      <div className={estilos.inferior}>
        <label className={estilos.buscador}>
          <IconoBuscar />
          <span className="solo-lectores">Buscar socio</span>
          <input
            type="search"
            value={borrador.busqueda}
            onChange={(evento) => cambiar({ busqueda: evento.target.value })}
            placeholder="Buscar por nombre, DNI o correo…"
          />
        </label>
        <div className={estilos.botones}>
          <Boton tipo="submit" tamano="compacto">
            Aplicar filtros
          </Boton>
          <button
            type="button"
            className={estilos.limpiar}
            disabled={!hayFiltros}
            onClick={() => {
              setBorrador(FILTROS_VACIOS);
              onAplicar(FILTROS_VACIOS);
            }}
          >
            Limpiar
          </button>
        </div>
      </div>
    </form>
  );
}
