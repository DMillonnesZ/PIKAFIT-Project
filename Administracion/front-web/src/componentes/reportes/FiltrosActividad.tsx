import { IconoLista, IconoPersonal, IconoRayo, IconoReloj } from "@/componentes/ui/Iconos";
import { MenuFiltros } from "@/componentes/ui/MenuFiltros";
import { FILTROS_ACTIVIDAD_VACIOS } from "@/constantes/reportes";
import type { FiltrosActividad as Filtros, ModuloBitacora, Opcion } from "@/tipos/reportes";
import estilos from "./FiltrosActividad.module.css";

interface Props {
  /** Módulos del panel con sus acciones (vienen del back). */
  modulos: readonly ModuloBitacora[];
  /** Quienes hicieron algo en el rango o en el registro. */
  responsables: readonly Opcion[];
  aplicados: Filtros;
  /** Nombre del registro cuyo historial se ve (plan, clínica, comunicado…). */
  nombreRegistro?: string;
  onCambiar: (filtros: Filtros) => void;
}

/**
 * Filtros de la bitácora (pestaña Actividad): módulo, acción y responsable, en el menú de filtros. Se aplican al
 * elegir; la acción va agrupada por módulo y elegirla fija su módulo. Si se llegó desde el
 * detalle de un registro, arriba se indica de cuál es el historial y se puede volver a toda la actividad.
 */
export function FiltrosActividad({ modulos, responsables, aplicados, nombreRegistro, onCambiar }: Props) {
  const modulo = modulos.find((opcion) => opcion.valor === aplicados.modulo);
  // Con un módulo elegido, solo sus acciones; si no, todas agrupadas por módulo
  const grupos = modulo ? [modulo] : modulos;
  // Si el responsable elegido ya no aparece en el rango, igual se muestra para poder quitarlo
  const listaResponsables =
    aplicados.responsable && !responsables.some((opcion) => opcion.valor === aplicados.responsable)
      ? [...responsables, { valor: aplicados.responsable, texto: "Persona elegida" }]
      : responsables;

  function cambiar(cambios: Partial<Filtros>) {
    if (cambios.modulo !== undefined) cambiarModulo(cambios.modulo);
    else if (cambios.accion !== undefined) cambiarAccion(cambios.accion);
    else onCambiar({ ...aplicados, ...cambios });
  }

  function cambiarModulo(valor: string) {
    const elegido = modulos.find((opcion) => opcion.valor === valor);
    // La acción elegida se conserva solo si es de ese módulo
    const accion = elegido?.acciones.some((opcion) => opcion.valor === aplicados.accion) ? aplicados.accion : "";
    onCambiar({ ...aplicados, modulo: valor, accion });
  }

  function cambiarAccion(valor: string) {
    // Elegir una acción sin módulo también fija su módulo (así la lista se acota)
    const deModulo = modulos.find((opcion) => opcion.acciones.some((accion) => accion.valor === valor));
    onCambiar({ ...aplicados, accion: valor, modulo: valor ? (deModulo?.valor ?? aplicados.modulo) : aplicados.modulo });
  }

  return (
    <div className={estilos.filtros}>
      {aplicados.registro && (
        <div className={estilos.registro}>
          <span className={estilos.iconoRegistro} aria-hidden="true">
            <IconoReloj tamano={16} />
          </span>
          <p>
            Historial de <strong>{nombreRegistro || "este registro"}</strong>
            <span> · todas las fechas</span>
          </p>
          <button type="button" onClick={() => onCambiar({ ...aplicados, registro: "" })}>
            Ver toda la actividad
          </button>
        </div>
      )}

      <div className={estilos.barra}>
        <MenuFiltros
          etiqueta="Filtros de la actividad"
          valores={aplicados}
          onCambiar={cambiar}
          categorias={[
            {
              clave: "modulo",
              etiqueta: "Módulo",
              Icono: IconoLista,
              opciones: [{ valor: "", texto: "Todos los módulos" }, ...modulos],
            },
            {
              clave: "accion",
              etiqueta: "Acción",
              Icono: IconoRayo,
              opciones: [
                { valor: "", texto: "Todas las acciones" },
                ...grupos.flatMap((grupo) => grupo.acciones.map((opcion) => ({ ...opcion, grupo: grupo.texto }))),
              ],
            },
            {
              clave: "responsable",
              etiqueta: "Responsable",
              Icono: IconoPersonal,
              opciones: [{ valor: "", texto: "Todas las personas" }, ...listaResponsables],
            },
          ]}
          hayOtros={Boolean(aplicados.registro)}
          onLimpiar={() => onCambiar(FILTROS_ACTIVIDAD_VACIOS)}
        />
      </div>
    </div>
  );
}
