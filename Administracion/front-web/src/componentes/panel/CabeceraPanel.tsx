import { IconoMenu } from "@/componentes/ui/Iconos";
import estilos from "./CabeceraPanel.module.css";

interface Props {
  menuAbierto: boolean;
  onAbrirMenu: () => void;
}

/**
 * Cabecera solo para celular: botón que abre la barra lateral y el logo.
 * En escritorio no se muestra; la barra lateral ya tiene el logo y el saludo del Inicio muestra la cuenta.
 */
export function CabeceraPanel({ menuAbierto, onAbrirMenu }: Props) {
  return (
    <header className={estilos.cabecera}>
      <button
        type="button"
        className={estilos.menu}
        onClick={onAbrirMenu}
        aria-label="Abrir el menú"
        aria-expanded={menuAbierto}
        aria-controls="barra-lateral"
      >
        <IconoMenu />
      </button>
      <span className={estilos.logo} role="img" aria-label="PikaFit">
        <span aria-hidden="true">PIKA</span>
        <span aria-hidden="true" className={estilos.fit}>
          FIT
        </span>
      </span>
    </header>
  );
}
