import { Boton } from "@/componentes/ui/Boton";
import estilos from "./BarraCambiosPendientes.module.css";

interface Props {
  /** true: el usuario intentó ir a otro apartado del menú con cambios sin guardar. */
  quiereSalir: boolean;
  guardando: boolean;
  onGuardar: () => void;
  onDescartar: () => void;
  /** Solo al querer salir: vuelve a la configuración sin perder nada. */
  onSeguirEditando: () => void;
}

/**
 * Barra fija abajo mientras haya cambios sin guardar en cualquier sección.
 * Si el usuario intenta salir, pregunta qué hacer con ellos antes de dejarlo ir.
 */
export function BarraCambiosPendientes({ quiereSalir, guardando, onGuardar, onDescartar, onSeguirEditando }: Props) {
  return (
    <div className={`${estilos.barra} ${quiereSalir ? estilos.alerta : ""}`} role="region" aria-label="Cambios sin guardar">
      <span className={estilos.punto} aria-hidden="true" />
      <div className={estilos.textos} aria-live="polite">
        <p className={estilos.titulo}>{quiereSalir ? "¿Salir sin guardar?" : "Tienes cambios sin guardar"}</p>
        <p className={estilos.mensaje}>
          {quiereSalir
            ? "Los cambios que no guardes se perderán."
            : "Guarda los cambios antes de salir de la configuración."}
        </p>
      </div>

      <div className={estilos.acciones}>
        {quiereSalir && (
          <Boton variante="discreto" onClick={onSeguirEditando} deshabilitado={guardando}>
            Seguir editando
          </Boton>
        )}
        <Boton variante="discreto" onClick={onDescartar} deshabilitado={guardando}>
          {quiereSalir ? "Salir sin guardar" : "Descartar"}
        </Boton>
        <Boton tamano="compacto" cargando={guardando} onClick={onGuardar}>
          {guardando ? "Guardando…" : quiereSalir ? "Guardar y salir" : "Guardar todos los cambios"}
        </Boton>
      </div>
    </div>
  );
}
