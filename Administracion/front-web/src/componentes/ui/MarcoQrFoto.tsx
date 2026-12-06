import estilos from "./MarcoQrFoto.module.css";

interface Props {
  /** Leyendo un QR: la línea recorre más rápido. */
  rapido?: boolean;
  /** Lector sin foco: el recuadro se apaga (gris, sin línea). */
  apagado?: boolean;
}

/**
 * Esquinas amarillas con la línea que recorre, del tamaño de la tarjeta con el QR de la foto de fondo de los
 * escáneres (recuadro 4:3 con la foto centrada al 24 %). Lo usan el lector, la cámara mientras enciende y recepción.
 */
export function MarcoQrFoto({ rapido = false, apagado = false }: Props) {
  return (
    <span
      className={`${estilos.marco} ${rapido ? estilos.rapido : ""} ${apagado ? estilos.apagado : ""}`}
      aria-hidden="true"
    >
      <span className={estilos.linea} />
    </span>
  );
}
