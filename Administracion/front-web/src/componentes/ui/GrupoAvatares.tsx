import { useEffect, useId, useLayoutEffect, useRef, useState, type CSSProperties } from "react";
import { createPortal } from "react-dom";
import { iniciales } from "@/utils/nombres";
import estilos from "./GrupoAvatares.module.css";

export interface PersonaAvatar {
  /** Único en el grupo (el identificador de la cuenta o del socio). */
  clave: string;
  nombre: string;
  /** Texto debajo del nombre en la lista (su sede, su estado…). */
  detalle?: string;
  /** Punto verde en el avatar de la lista: la cuenta está activa. */
  activa?: boolean;
}

interface Props {
  /** Las personas que se pueden mostrar con nombre (las primeras van en los círculos). */
  personas: readonly PersonaAvatar[];
  /** Cuántas son en total; puede ser más que las que llegaron con nombre. Por defecto, personas.length. */
  total?: number;
  /** Círculos visibles antes del "+N". */
  maximo?: number;
  /** Para el lector de pantalla y el título de la lista: "Socios con este plan". */
  etiqueta: string;
  /** Texto cuando no hay nadie. */
  vacio?: string;
}

const COLORES = 6;
const ANCHO_LISTA = 260;
const MARGEN = 8;

/** Siempre el mismo color para el mismo nombre, para reconocer a la persona en todas las pantallas. */
function tono(nombre: string): string {
  let suma = 0;
  for (const letra of nombre) suma = (suma * 31 + letra.charCodeAt(0)) % 997;
  return estilos[`tono${suma % COLORES}`];
}

function Avatar({ persona, chico = false }: { persona: PersonaAvatar; chico?: boolean }) {
  return (
    <span className={`${estilos.avatar} ${chico ? estilos.chico : ""} ${tono(persona.nombre)}`} aria-hidden="true">
      {iniciales(persona.nombre)}
      {chico && persona.activa && <span className={estilos.punto} />}
    </span>
  );
}

/**
 * Círculos con las iniciales de varias personas, superpuestos, y un "+N" que abre la lista del resto.
 * La lista se dibuja en el body (ninguna tabla la recorta) y se cierra con Esc, al pulsar fuera o al desplazar.
 */
export function GrupoAvatares({ personas, total = personas.length, maximo = 4, etiqueta, vacio = "—" }: Props) {
  const [abierta, setAbierta] = useState(false);
  const [posicion, setPosicion] = useState<CSSProperties>({});
  const boton = useRef<HTMLButtonElement>(null);
  const lista = useRef<HTMLDivElement>(null);
  const id = useId();

  const visibles = personas.slice(0, maximo);
  const ocultas = personas.slice(maximo);
  const restantes = Math.max(0, total - visibles.length);
  const sinNombre = Math.max(0, total - personas.length);

  useLayoutEffect(() => {
    if (!abierta || !boton.current || !lista.current) return;
    const caja = boton.current.getBoundingClientRect();
    const alto = lista.current.offsetHeight;
    const cabeAbajo = caja.bottom + MARGEN + alto <= window.innerHeight;
    setPosicion({
      top: cabeAbajo ? caja.bottom + 6 : Math.max(MARGEN, caja.top - 6 - alto),
      left: Math.max(MARGEN, Math.min(caja.left, window.innerWidth - ANCHO_LISTA - MARGEN)),
    });
  }, [abierta]);

  useEffect(() => {
    if (!abierta) return;
    const cerrar = () => setAbierta(false);
    const alPulsar = (evento: PointerEvent) => {
      const objetivo = evento.target as Node;
      if (!lista.current?.contains(objetivo) && !boton.current?.contains(objetivo)) cerrar();
    };
    const alTeclear = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") {
        cerrar();
        boton.current?.focus();
      }
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear);
    window.addEventListener("resize", cerrar);
    // Desplazar la página lo cierra (quedaría flotando fuera de lugar); desplazar dentro de la lista, no
    const alDesplazar = (evento: Event) => {
      if (!lista.current?.contains(evento.target as Node)) cerrar();
    };
    window.addEventListener("scroll", alDesplazar, true);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear);
      window.removeEventListener("resize", cerrar);
      window.removeEventListener("scroll", alDesplazar, true);
    };
  }, [abierta]);

  if (total === 0) return <span className={estilos.vacio}>{vacio}</span>;

  return (
    <span className={estilos.grupo} role="group" aria-label={`${etiqueta}: ${total}`}>
      {visibles.map((persona) => (
        <span key={persona.clave} className={estilos.circulo} title={persona.nombre}>
          <Avatar persona={persona} />
        </span>
      ))}
      {restantes > 0 && (
        <button
          ref={boton}
          type="button"
          className={`${estilos.circulo} ${estilos.mas} ${abierta ? estilos.abierto : ""}`}
          aria-label={`Ver ${restantes} más`}
          aria-haspopup="dialog"
          aria-expanded={abierta}
          aria-controls={abierta ? id : undefined}
          onClick={() => setAbierta((valor) => !valor)}
        >
          +{restantes}
        </button>
      )}
      {abierta &&
        createPortal(
          <div ref={lista} id={id} role="dialog" aria-label={etiqueta} className={estilos.lista}
               style={{ ...posicion, width: ANCHO_LISTA }}>
            <p className={estilos.titulo}>{etiqueta}</p>
            <ul>
              {ocultas.map((persona) => (
                <li key={persona.clave}>
                  <Avatar persona={persona} chico />
                  <span className={estilos.textos}>
                    <span className={estilos.nombre}>{persona.nombre}</span>
                    {persona.detalle && <span className={estilos.detalle}>{persona.detalle}</span>}
                  </span>
                </li>
              ))}
            </ul>
            {sinNombre > 0 && <p className={estilos.pie}>y {sinNombre} más</p>}
          </div>,
          document.body,
        )}
    </span>
  );
}
