import { CampoTexto, type PropsCampoTexto } from "./CampoTexto";
import estilos from "./CampoTexto.module.css";
import { IconoCandado, IconoOjo, IconoOjoTachado } from "./Iconos";

interface Props extends Omit<PropsCampoTexto, "tipo" | "icono" | "accion"> {
  /** Lo controla el padre: decide si la contraseña se ve. */
  visible: boolean;
  onAlternarVisible: () => void;
}

export function CampoContrasena({ visible, onAlternarVisible, ...resto }: Props) {
  return (
    <CampoTexto
      {...resto}
      tipo={visible ? "text" : "password"}
      icono={<IconoCandado />}
      accion={
        <button
          type="button"
          className={estilos.alternar}
          // Evita que el campo pierda el foco al pulsar el ojo
          onMouseDown={(e) => e.preventDefault()}
          onClick={onAlternarVisible}
          aria-label={visible ? "Ocultar contraseña" : "Mostrar contraseña"}
          aria-pressed={visible}
        >
          {visible ? <IconoOjoTachado /> : <IconoOjo />}
        </button>
      }
    />
  );
}