import { IconoClinicas, IconoSedes, IconoTacho } from "@/componentes/ui/Iconos";
import { TEXTO_ESTADO } from "@/constantes/personal";
import type { MiembroPersonal } from "@/tipos/personal";
import { iniciales } from "@/utils/nombres";
import estilos from "./FilaPersonal.module.css";

interface Props {
  miembro: MiembroPersonal;
  /** La cuenta con la sesión abierta: no puede eliminarse. */
  esUsted: boolean;
  /** Muestra su clínica (en la pantalla de una clínica todas son de la misma y no se repite). */
  conClinica?: boolean;
  /** Solo consulta: sin DNI (el back no lo envía) ni acciones. */
  soloLectura?: boolean;
  /** Se está reenviando su código. */
  reenviando: boolean;
  /** Segundos que faltan para poder pedir otro código (el back exige 60 entre uno y otro). */
  esperaSegundos: number;
  onEditar: () => void;
  onEliminar: () => void;
  onReenviar: () => void;
}

/** Una cuenta del personal: avatar con iniciales, nombre y correo, DNI, estado y acciones. */
export function FilaPersonal({
  miembro,
  esUsted,
  conClinica = true,
  soloLectura = false,
  reenviando,
  esperaSegundos,
  onEditar,
  onEliminar,
  onReenviar,
}: Props) {
  const nombre = `${miembro.nombres} ${miembro.apellidos}`;
  const inactivo = miembro.estado === "inactivo";

  return (
    <li className={`${estilos.fila} ${inactivo ? estilos.inactiva : ""} ${soloLectura ? estilos.consulta : ""}`}>
      <div className={estilos.persona}>
        <span className={estilos.avatar} aria-hidden="true">
          {iniciales(miembro.nombres, miembro.apellidos)}
        </span>
        <div className={estilos.textos}>
          <p className={estilos.nombre}>
            {nombre}
            {esUsted && <span className={estilos.usted}>Tú</span>}
          </p>
          <p className={estilos.correo}>{miembro.correo}</p>
          {conClinica && miembro.clinica && (
            <p className={estilos.sede}>
              <IconoClinicas tamano={13} />
              <span>{miembro.clinica.nombre}</span>
            </p>
          )}
          {miembro.sede && (
            <p className={`${estilos.sede} ${miembro.sede.principal ? estilos.sedePrincipal : ""}`}>
              <IconoSedes tamano={13} />
              <span>
                {miembro.sede.nombre}
                {miembro.cargo === "gerente_general" ? " · acceso total" : miembro.sede.principal && " · principal"}
              </span>
            </p>
          )}
        </div>
      </div>

      {/* Dato con su etiqueta arriba, como en una ficha */}
      {!soloLectura && (
        <p className={estilos.dni}>
          <span className={estilos.etiqueta}>DNI</span>
          <span className={estilos.valor}>{miembro.dni || "—"}</span>
        </p>
      )}

      <p className={`${estilos.estado} ${estilos[miembro.estado]}`}>
        <span className={estilos.punto} aria-hidden="true" />
        {TEXTO_ESTADO[miembro.estado]}
      </p>

      {!soloLectura && (
        <div className={estilos.acciones}>
          {miembro.estado === "pendiente" && (
            <button
              type="button"
              className={estilos.accion}
              onClick={onReenviar}
              disabled={reenviando || esperaSegundos > 0}
              title={esperaSegundos > 0 ? "Entre un código y otro hay que esperar un minuto" : undefined}
            >
              {reenviando ? "Enviando…" : esperaSegundos > 0 ? `Reenviar en ${esperaSegundos} s` : "Reenviar código"}
            </button>
          )}
          <button type="button" className={estilos.accion} onClick={onEditar} aria-label={`Editar a ${nombre}`}>
            Editar
          </button>
          {!esUsted && (
            <button
              type="button"
              className={`${estilos.accion} ${estilos.eliminar}`}
              onClick={onEliminar}
              aria-label={`Eliminar a ${nombre}`}
              title="Eliminar"
            >
              <IconoTacho tamano={16} />
            </button>
          )}
        </div>
      )}
    </li>
  );
}
