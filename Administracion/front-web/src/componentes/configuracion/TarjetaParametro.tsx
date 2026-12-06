import type { ComponentType, CSSProperties } from "react";
import type { PropsIcono } from "@/componentes/ui/Iconos";
import type { Parametro } from "@/tipos/parametros";
import { formatearFecha } from "@/utils/tiempo";
import estilos from "./TarjetaParametro.module.css";

interface Props {
  parametro: Parametro;
  Icono: ComponentType<PropsIcono>;
  /** Valor que se muestra: el vigente o el que el usuario deslizó y aún no guardó. */
  valor: number;
  /** Mensaje del back si rechazó el valor (por ejemplo, los dos RPE cruzados). */
  error?: string;
  deshabilitado: boolean;
  onCambiar: (valor: number) => void;
}

/**
 * Tarjeta de un parámetro: ícono, valor, barra deslizable y su estado.
 * El valor solo se cambia con la barra, que no permite salir del rango; el back igual lo vuelve a validar.
 */
export function TarjetaParametro({ parametro, Icono, valor, error, deshabilitado, onCambiar }: Props) {
  const { clave, nombre, descripcion, unidad, minimo, maximo, por_defecto, fecha_actualizacion } = parametro;
  const modificado = valor !== parametro.valor;
  const distintoDelDefecto = valor !== por_defecto;
  const progreso = maximo > minimo ? ((valor - minimo) / (maximo - minimo)) * 100 : 0;

  const idNombre = `parametro-${clave}-nombre`;
  const idError = `parametro-${clave}-error`;

  const clases = [estilos.tarjeta, modificado && estilos.modificada, error && estilos.conError]
    .filter(Boolean)
    .join(" ");

  return (
    <article className={clases}>
      <div className={estilos.superior}>
        <span className={estilos.icono}>
          <Icono tamano={24} />
        </span>
        {/* Solo muestra el valor: el lector de pantalla lo lee desde la barra */}
        <span className={estilos.valor} aria-hidden="true">
          <strong className={estilos.numero}>{valor}</strong>
          <span className={estilos.unidad}>{unidad}</span>
        </span>
      </div>

      <p id={idNombre} className={estilos.nombre}>
        {nombre}
      </p>
      <p className={estilos.descripcion}>{descripcion}</p>

      <input
        className={estilos.deslizador}
        type="range"
        min={minimo}
        max={maximo}
        step={1}
        value={valor}
        disabled={deshabilitado}
        onChange={(evento) => onCambiar(Number(evento.target.value))}
        aria-labelledby={idNombre}
        aria-valuetext={`${valor} ${unidad}`}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? idError : undefined}
        style={{ "--progreso": `${progreso}%` } as CSSProperties}
      />
      <div className={estilos.limites} aria-hidden="true">
        <span>{minimo}</span>
        <span>{maximo}</span>
      </div>

      {error && (
        <p id={idError} className={`${estilos.error} anim-entrar-arriba`}>
          {error}
        </p>
      )}

      {/* El pie solo aparece si hay algo que decir: la fecha del último cambio o un valor distinto al de por defecto */}
      {((!modificado && fecha_actualizacion) || distintoDelDefecto) && (
        <div className={estilos.pie}>
          <span className={estilos.estado}>
            {!modificado && fecha_actualizacion && `Modificado el ${formatearFecha(fecha_actualizacion)}`}
          </span>
          {distintoDelDefecto && (
            <button
              type="button"
              className={estilos.restablecer}
              onClick={() => onCambiar(por_defecto)}
              disabled={deshabilitado}
              title={`Vuelve a ${por_defecto} ${unidad}`}
            >
              Restablecer por defecto
            </button>
          )}
        </div>
      )}
    </article>
  );
}
