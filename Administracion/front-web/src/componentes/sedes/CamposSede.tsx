import { useId, type ReactNode } from "react";
import estilos from "./CamposSede.module.css";

interface PropsBase {
  etiqueta: string;
  error?: string;
  /** Texto gris debajo (cuando no hay error). */
  ayuda?: string;
}

/** Misma caja que CampoTexto, con la etiqueta siempre arriba (como cuando CampoTexto tiene texto). */
function Envoltura({ id, etiqueta, error, ayuda, children }: PropsBase & { id: string; children: ReactNode }) {
  return (
    <div className={estilos.grupo}>
      <div className={`${estilos.caja} ${error ? estilos.conError : ""}`}>
        {children}
        <label htmlFor={id} className={estilos.etiqueta}>
          {etiqueta}
        </label>
      </div>
      {error ? (
        <p id={`${id}-error`} className={`${estilos.error} anim-entrar-arriba`}>
          {error}
        </p>
      ) : (
        ayuda && <p className={estilos.ayuda}>{ayuda}</p>
      )}
    </div>
  );
}

interface PropsSeleccion extends PropsBase {
  valor: string;
  onCambiar: (valor: string) => void;
  opciones: readonly { valor: string; texto: string }[];
  /** Primera opción vacía ("Elige…"). */
  vacio?: string;
  deshabilitado?: boolean;
}

export function CampoSeleccion({ etiqueta, error, ayuda, valor, onCambiar, opciones, vacio, deshabilitado }: PropsSeleccion) {
  const id = useId();
  return (
    <Envoltura id={id} etiqueta={etiqueta} error={error} ayuda={ayuda}>
      <select
        id={id}
        className={estilos.control}
        value={valor}
        disabled={deshabilitado}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(evento) => onCambiar(evento.target.value)}
      >
        {vacio !== undefined && <option value="">{vacio}</option>}
        {opciones.map((opcion) => (
          <option key={opcion.valor} value={opcion.valor}>
            {opcion.texto}
          </option>
        ))}
      </select>
    </Envoltura>
  );
}

interface PropsAreaTexto extends PropsBase {
  valor: string;
  onCambiar: (valor: string) => void;
  maximo: number;
  pista?: string;
  filas?: number;
}

export function CampoAreaTexto({ etiqueta, error, valor, onCambiar, maximo, pista, filas = 3 }: PropsAreaTexto) {
  const id = useId();
  return (
    <Envoltura id={id} etiqueta={etiqueta} error={error} ayuda={`${valor.length}/${maximo} caracteres`}>
      <textarea
        id={id}
        className={`${estilos.control} ${estilos.area}`}
        value={valor}
        rows={filas}
        maxLength={maximo}
        placeholder={pista}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(evento) => onCambiar(evento.target.value)}
      />
    </Envoltura>
  );
}

interface PropsHora extends PropsBase {
  valor: string;
  onCambiar: (valor: string) => void;
}

export function CampoHora({ etiqueta, error, valor, onCambiar }: PropsHora) {
  const id = useId();
  return (
    <Envoltura id={id} etiqueta={etiqueta} error={error}>
      <input
        id={id}
        type="time"
        className={estilos.control}
        value={valor}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(evento) => onCambiar(evento.target.value)}
      />
    </Envoltura>
  );
}

interface PropsFecha extends PropsBase {
  /** "AAAA-MM-DD" o vacío. */
  valor: string;
  onCambiar: (valor: string) => void;
  minimo?: string;
  maximo?: string;
}

export function CampoFecha({ etiqueta, error, ayuda, valor, onCambiar, minimo, maximo }: PropsFecha) {
  const id = useId();
  return (
    <Envoltura id={id} etiqueta={etiqueta} error={error} ayuda={ayuda}>
      <input
        id={id}
        type="date"
        className={estilos.control}
        value={valor}
        min={minimo}
        max={maximo}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(evento) => onCambiar(evento.target.value)}
      />
    </Envoltura>
  );
}

interface PropsFechaHora extends PropsBase {
  /** "2026-11-25T09:00" en la hora local (lo que maneja el input). */
  valor: string;
  onCambiar: (valor: string) => void;
  minimo?: string;
}

/** Fecha y hora juntas (programar un comunicado, su fecha de fin). */
export function CampoFechaHora({ etiqueta, error, ayuda, valor, onCambiar, minimo }: PropsFechaHora) {
  const id = useId();
  return (
    <Envoltura id={id} etiqueta={etiqueta} error={error} ayuda={ayuda}>
      <input
        id={id}
        type="datetime-local"
        className={estilos.control}
        value={valor}
        min={minimo}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        onChange={(evento) => onCambiar(evento.target.value)}
      />
    </Envoltura>
  );
}

interface PropsInterruptor {
  titulo: string;
  detalle: string;
  activo: boolean;
  onCambiar: (activo: boolean) => void;
  deshabilitado?: boolean;
}

/** Fila con texto a la izquierda y el interruptor a la derecha (mismo diseño que "Cuenta activa" de Personal). */
export function Interruptor({ titulo, detalle, activo, onCambiar, deshabilitado = false }: PropsInterruptor) {
  return (
    <label className={`${estilos.interruptor} ${deshabilitado ? estilos.interruptorFijo : ""}`}>
      <span className={estilos.textoInterruptor}>
        {titulo}
        <small>{detalle}</small>
      </span>
      <input
        type="checkbox"
        role="switch"
        checked={activo}
        disabled={deshabilitado}
        onChange={(evento) => onCambiar(evento.target.checked)}
      />
    </label>
  );
}
