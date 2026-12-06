import { useEffect, useId, useLayoutEffect, useRef, useState, type KeyboardEvent } from "react";
import { createPortal } from "react-dom";
import { IconoChevronDerecha } from "./Iconos";
import estilos from "./Selector.module.css";

export interface OpcionSelector {
  valor: string;
  texto: string;
}

interface Props {
  valor: string;
  opciones: readonly OpcionSelector[];
  onCambiar: (valor: string) => void;
  /** Primera opción vacía ("Elige…", "Todas las sedes"): también se puede elegir. */
  vacio?: string;
  deshabilitado?: boolean;
  /** Para el <label htmlFor> del campo. */
  id?: string;
  /** Clase del botón (la del campo donde va: borde, alto, fondo). */
  className?: string;
  /** Nombre para lectores de pantalla cuando no hay <label>. */
  etiqueta?: string;
  invalido?: boolean;
  descripcion?: string;
}

const MARGEN = 8;
const ALTO_MAXIMO = 280;

/**
 * Lista desplegable propia del panel (en lugar del <select> del sistema): botón con la opción elegida y una lista con
 * el mismo diseño en todos los navegadores. Se maneja con teclado (flechas, Inicio, Fin, Enter, Esc y la primera
 * letra) y se dibuja dentro del panel o ventana que la contiene, sobre todo lo demás, sin que la recorte un scroll.
 */
export function Selector({
  valor,
  opciones,
  onCambiar,
  vacio,
  deshabilitado = false,
  id,
  className = "",
  etiqueta,
  invalido = false,
  descripcion,
}: Props) {
  const idLista = useId();
  const [abierto, setAbierto] = useState(false);
  const [activa, setActiva] = useState(0);
  const [contenedor, setContenedor] = useState<HTMLElement>(document.body);
  const boton = useRef<HTMLButtonElement>(null);
  const lista = useRef<HTMLUListElement>(null);
  const todas = vacio === undefined ? opciones : [{ valor: "", texto: vacio }, ...opciones];
  const elegida = todas.find((opcion) => opcion.valor === valor);

  function abrir() {
    if (deshabilitado || todas.length === 0) return;
    setContenedor(boton.current?.closest("dialog") ?? document.body);
    setActiva(Math.max(0, todas.findIndex((opcion) => opcion.valor === valor)));
    setAbierto(true);
  }

  function cerrar(devolverFoco = true) {
    setAbierto(false);
    if (devolverFoco) boton.current?.focus();
  }

  function elegir(indice: number) {
    const opcion = todas[indice];
    if (opcion && opcion.valor !== valor) onCambiar(opcion.valor);
    cerrar();
  }

  // Debajo del botón (o encima si no cabe), al menos de su ancho; dentro de un panel animado, "fixed" se corrige
  function colocar() {
    if (!boton.current || !lista.current) return;
    const caja = boton.current.getBoundingClientRect();
    const elemento = lista.current;
    elemento.style.minWidth = `${caja.width}px`;
    const alto = Math.min(elemento.scrollHeight, ALTO_MAXIMO);
    const cabeAbajo = caja.bottom + 4 + alto + MARGEN <= window.innerHeight;
    const top = cabeAbajo ? caja.bottom + 4 : Math.max(MARGEN, caja.top - 4 - alto);
    const left = Math.max(MARGEN, Math.min(caja.left, window.innerWidth - elemento.offsetWidth - MARGEN));
    elemento.style.animation = "none";
    elemento.style.top = `${top}px`;
    elemento.style.left = `${left}px`;
    const real = elemento.getBoundingClientRect();
    elemento.style.top = `${2 * top - real.top}px`;
    elemento.style.left = `${2 * left - real.left}px`;
    elemento.style.animation = "";
  }

  useLayoutEffect(() => {
    if (!abierto) return;
    colocar();
    lista.current?.focus({ preventScroll: true });
  }, [abierto]);

  // La opción activa siempre a la vista (solo se desplaza la lista: scrollIntoView movería también el panel)
  useEffect(() => {
    const elemento = lista.current;
    const opcion = elemento?.children[activa] as HTMLElement | undefined;
    if (!abierto || !elemento || !opcion) return;
    if (opcion.offsetTop < elemento.scrollTop) elemento.scrollTop = opcion.offsetTop;
    else if (opcion.offsetTop + opcion.offsetHeight > elemento.scrollTop + elemento.clientHeight) {
      elemento.scrollTop = opcion.offsetTop + opcion.offsetHeight - elemento.clientHeight;
    }
  }, [abierto, activa]);

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      const objetivo = evento.target as Node;
      if (!lista.current?.contains(objetivo) && !boton.current?.contains(objetivo)) setAbierto(false);
    };
    // Si se desplaza la página o el panel, la lista acompaña al botón; si el botón sale de la vista, se cierra
    const alDesplazar = (evento: Event) => {
      if (lista.current?.contains(evento.target as Node) || !boton.current) return;
      const caja = boton.current.getBoundingClientRect();
      if (caja.bottom < 0 || caja.top > window.innerHeight) setAbierto(false);
      else colocar();
    };
    const alRedimensionar = () => setAbierto(false);
    document.addEventListener("pointerdown", alPulsar);
    window.addEventListener("scroll", alDesplazar, true);
    window.addEventListener("resize", alRedimensionar);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      window.removeEventListener("scroll", alDesplazar, true);
      window.removeEventListener("resize", alRedimensionar);
    };
  }, [abierto]);

  function teclaEnBoton(evento: KeyboardEvent<HTMLButtonElement>) {
    if (["ArrowDown", "ArrowUp", "Enter", " "].includes(evento.key)) {
      evento.preventDefault();
      abrir();
    }
  }

  function teclaEnLista(evento: KeyboardEvent<HTMLUListElement>) {
    const ultimo = todas.length - 1;
    const mover: Record<string, number> = {
      ArrowDown: Math.min(ultimo, activa + 1),
      ArrowUp: Math.max(0, activa - 1),
      Home: 0,
      End: ultimo,
      PageDown: Math.min(ultimo, activa + 8),
      PageUp: Math.max(0, activa - 8),
    };
    if (evento.key in mover) {
      evento.preventDefault();
      setActiva(mover[evento.key]);
    } else if (evento.key === "Enter" || evento.key === " ") {
      evento.preventDefault();
      elegir(activa);
    } else if (evento.key === "Escape") {
      // Solo cierra la lista, no el panel que la contiene
      evento.preventDefault();
      evento.stopPropagation();
      cerrar();
    } else if (evento.key === "Tab") {
      cerrar(false);
    } else if (evento.key.length === 1) {
      // La primera opción que empieza con esa letra (después de la actual)
      const letra = evento.key.toLowerCase();
      const orden = [...todas.slice(activa + 1), ...todas.slice(0, activa + 1)];
      const siguiente = orden.find((opcion) => opcion.texto.toLowerCase().startsWith(letra));
      if (siguiente) setActiva(todas.indexOf(siguiente));
    }
  }

  return (
    <>
      <button
        ref={boton}
        id={id}
        type="button"
        className={`${className} ${estilos.disparador}`}
        role="combobox"
        aria-haspopup="listbox"
        aria-expanded={abierto}
        aria-controls={abierto ? idLista : undefined}
        aria-label={etiqueta}
        aria-invalid={invalido || undefined}
        aria-describedby={descripcion}
        disabled={deshabilitado}
        onClick={() => (abierto ? cerrar() : abrir())}
        onKeyDown={teclaEnBoton}
      >
        <span className={`${estilos.texto} ${elegida && elegida.valor === "" ? estilos.textoVacio : ""}`}>
          {elegida?.texto ?? ""}
        </span>
        <span className={`${estilos.flecha} ${abierto ? estilos.flechaAbierta : ""}`} aria-hidden="true">
          <IconoChevronDerecha tamano={16} />
        </span>
      </button>
      {abierto &&
        createPortal(
          <ul
            ref={lista}
            id={idLista}
            role="listbox"
            tabIndex={-1}
            className={estilos.lista}
            aria-activedescendant={`${idLista}-${activa}`}
            onKeyDown={teclaEnLista}
          >
            {todas.map((opcion, i) => (
              <li
                key={opcion.valor || "vacio"}
                id={`${idLista}-${i}`}
                role="option"
                aria-selected={opcion.valor === valor}
                className={[
                  estilos.opcion,
                  i === activa ? estilos.activa : "",
                  opcion.valor === valor ? estilos.elegida : "",
                ].join(" ")}
                onPointerMove={() => setActiva(i)}
                onClick={() => elegir(i)}
              >
                {opcion.texto}
              </li>
            ))}
          </ul>,
          contenedor,
        )}
    </>
  );
}
