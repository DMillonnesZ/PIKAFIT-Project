import { GrupoAvatares } from "@/componentes/ui/GrupoAvatares";
import { IconoSedes } from "@/componentes/ui/Iconos";
import { MenuAcciones, type AccionMenu } from "@/componentes/ui/MenuAcciones";
import type { Sede } from "@/tipos/sedes";
import { formatearTelefono, horarioDe, zonaDe } from "@/utils/sedes";
import estilos from "./FilaSede.module.css";

interface Props {
  sede: Sede;
  /** La sede del administrador con la sesión abierta. */
  esTuya: boolean;
  /** Administración general: puede editar; un administrador de sede solo ve el detalle. */
  puedeGestionar: boolean;
  onVer: () => void;
  onEditar: () => void;
  onPrincipal: () => void;
  onCambiarEstado: () => void;
  onEliminar: () => void;
}

/** Motivo por el que una sede no se puede desactivar ni eliminar (las mismas reglas del back). */
function bloqueo(sede: Sede): string | undefined {
  if (sede.principal) return "Es la sede principal";
  const asignados = sede.administradores.length;
  if (asignados) return `Tiene ${asignados} ${asignados === 1 ? "jefe de sede asignado" : "jefes de sede asignados"}`;
  return undefined;
}

/** Una sede en la tabla: foto, nombre y marcas, dirección, teléfono, horario, personal, estado y acciones. */
export function FilaSede({ sede, esTuya, puedeGestionar, onVer, onEditar, onPrincipal, onCambiarEstado, onEliminar }: Props) {
  const motivo = bloqueo(sede);
  const acciones: AccionMenu[] = [
    { etiqueta: "Ver detalle", onElegir: onVer },
    { etiqueta: "Editar", onElegir: onEditar },
    ...(sede.principal
      ? []
      : [{ etiqueta: "Establecer como principal", onElegir: onPrincipal, motivo: sede.activa ? undefined : "Actívala primero" }]),
    sede.activa
      ? { etiqueta: "Desactivar", onElegir: onCambiarEstado, motivo }
      : { etiqueta: "Activar", onElegir: onCambiarEstado },
    { etiqueta: "Eliminar", onElegir: onEliminar, peligro: true, motivo },
  ];

  return (
    <tr className={`${estilos.fila} ${sede.activa ? "" : estilos.inactiva}`}>
      <td className={estilos.celdaSede}>
        <div className={estilos.sede}>
        {sede.foto_url ? (
          <img className={estilos.foto} src={sede.foto_url} alt="" loading="lazy" />
        ) : (
          <span className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
            <IconoSedes tamano={20} />
          </span>
        )}
        <div className={estilos.textos}>
          <button type="button" className={estilos.nombre} onClick={onVer}>
            {sede.nombre}
          </button>
          <div className={estilos.marcas}>
            {sede.principal && (
              <span className={`${estilos.marca} ${estilos.principal}`}>
                Principal
              </span>
            )}
            {esTuya && <span className={estilos.marca}>Tu sede</span>}
          </div>
        </div>
        </div>
      </td>
      <td className={estilos.direccion}>
        <span className={estilos.etiquetaMovil}>Dirección</span>
        <span className={estilos.principalTexto}>{sede.direccion}</span>
        <span className={estilos.secundario}>{zonaDe(sede)}</span>
      </td>
      <td className={estilos.dato}>
        <span className={estilos.etiquetaMovil}>Teléfono</span>
        <span className={estilos.principalTexto}>{formatearTelefono(sede.telefono)}</span>
        {sede.telefono_secundario && (
          <span className={estilos.secundario}>{formatearTelefono(sede.telefono_secundario)}</span>
        )}
      </td>
      <td className={estilos.dato}>
        <span className={estilos.etiquetaMovil}>Horario</span>
        <span className={estilos.principalTexto}>{horarioDe(sede)}</span>
      </td>
      <td className={`${estilos.dato} ${estilos.personal}`}>
        <span className={estilos.etiquetaMovil}>Personal</span>
        <GrupoAvatares
          personas={sede.administradores.map((persona) => ({
            clave: persona.identificador,
            nombre: persona.nombre,
            detalle: sede.principal ? "Gerencia general" : "Jefe de sede",
          }))}
          maximo={3}
          etiqueta={`Personal de ${sede.nombre}`}
          vacio="Sin asignar"
        />
      </td>
      <td>
        <span className={`${estilos.estado} ${sede.activa ? estilos.activa : estilos.apagada}`}>
          <span className={estilos.punto} aria-hidden="true" />
          {sede.activa ? "Activa" : "Inactiva"}
        </span>
      </td>
      <td className={estilos.acciones}>
        {puedeGestionar ? (
          <MenuAcciones etiqueta={`Acciones de ${sede.nombre}`} acciones={acciones} />
        ) : (
          <button type="button" className={estilos.ver} onClick={onVer}>
            Ver
          </button>
        )}
      </td>
    </tr>
  );
}
