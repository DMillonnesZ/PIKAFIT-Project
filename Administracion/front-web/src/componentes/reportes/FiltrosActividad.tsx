import { IconoReloj } from "@/componentes/ui/Iconos";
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
 * Filtros de la bitácora (pestaña Actividad): módulo, acción y responsable. Se aplican al elegir. Si se llegó desde el
 * detalle de un registro, arriba se indica de cuál es el historial y se puede volver a toda la actividad.
 */
export function FiltrosActividad({ modulos, responsables, aplicados, nombreRegistro, onCambiar }: Props) {
  const modulo = modulos.find((opcion) => opcion.valor === aplicados.modulo);
  // Con un módulo elegido, solo sus acciones; si no, todas agrupadas por módulo
  const grupos = modulo ? [modulo] : modulos;
  const hayFiltros = Boolean(aplicados.modulo || aplicados.accion || aplicados.responsable || aplicados.registro);
  // Si el responsable elegido ya no aparece en el rango, igual se muestra para poder quitarlo
  const listaResponsables =
    aplicados.responsable && !responsables.some((opcion) => opcion.valor === aplicados.responsable)
      ? [...responsables, { valor: aplicados.responsable, texto: "Persona elegida" }]
      : responsables;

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
        <label className={estilos.campo}>
          <span className={estilos.etiqueta}>Módulo</span>
          <select value={aplicados.modulo} onChange={(evento) => cambiarModulo(evento.target.value)}>
            <option value="">Todos los módulos</option>
            {modulos.map((opcion) => (
              <option key={opcion.valor} value={opcion.valor}>
                {opcion.texto}
              </option>
            ))}
          </select>
        </label>
        <label className={estilos.campo}>
          <span className={estilos.etiqueta}>Acción</span>
          <select value={aplicados.accion} onChange={(evento) => cambiarAccion(evento.target.value)}>
            <option value="">Todas las acciones</option>
            {grupos.map((grupo) => (
              <optgroup key={grupo.valor} label={grupo.texto}>
                {grupo.acciones.map((opcion) => (
                  <option key={opcion.valor} value={opcion.valor}>
                    {opcion.texto}
                  </option>
                ))}
              </optgroup>
            ))}
          </select>
        </label>
        <label className={estilos.campo}>
          <span className={estilos.etiqueta}>Responsable</span>
          <select
            value={aplicados.responsable}
            onChange={(evento) => onCambiar({ ...aplicados, responsable: evento.target.value })}
          >
            <option value="">Todas las personas</option>
            {listaResponsables.map((opcion) => (
              <option key={opcion.valor} value={opcion.valor}>
                {opcion.texto}
              </option>
            ))}
          </select>
        </label>
        <button
          type="button"
          className={estilos.limpiar}
          disabled={!hayFiltros}
          onClick={() => onCambiar(FILTROS_ACTIVIDAD_VACIOS)}
        >
          Limpiar filtros
        </button>
      </div>
    </div>
  );
}
