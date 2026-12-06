import { useEffect, useId, useLayoutEffect, useRef, useState, type ComponentType, type CSSProperties } from "react";
import { createPortal } from "react-dom";
import { normalizarBusqueda } from "@/utils/identificadores";
import { IconoBuscar, IconoFiltro, type PropsIcono } from "./Iconos";
import estilos from "./MenuFiltros.module.css";

export interface OpcionFiltro {
  valor: string;
  texto: string;
  /** Encabezado bajo el que va la opción (por ejemplo, el módulo de una acción). */
  grupo?: string;
}

interface Base<T> {
  clave: keyof T & string;
  etiqueta: string;
  Icono: ComponentType<PropsIcono>;
}

/**
 * Opciones de una categoría. Con varias, se marcan las que se quieran (casillas) y el valor es la lista separada por
 * comas ("" = sin filtrar). Si no, se elige una (porDefecto, "" si no se indica, es la que significa "sin filtrar").
 */
export interface FiltroOpciones<T> extends Base<T> {
  tipo?: "opciones";
  varias?: boolean;
  opciones: readonly OpcionFiltro[];
  porDefecto?: string;
}

/** Rango de fechas: clave es la del "desde" y hasta la del "hasta" (AAAA-MM-DD). */
export interface FiltroFechas<T> extends Base<T> {
  tipo: "fechas";
  hasta: keyof T & string;
  maximo?: string;
}

export type CategoriaFiltro<T> = FiltroOpciones<T> | FiltroFechas<T>;

interface Props<T> {
  categorias: readonly CategoriaFiltro<T>[];
  valores: T;
  onCambiar: (cambios: Partial<T>) => void;
  /** Para los lectores de pantalla: "Filtros de socios". */
  etiqueta: string;
  /** "Limpiar" junto al botón: quita los filtros y lo demás de la pantalla (la búsqueda). */
  onLimpiar: () => void;
  /** Hay algo más que limpiar aunque no haya filtros (texto en la búsqueda). */
  hayOtros?: boolean;
}

const ANCHO = 340;
const MARGEN = 8;

function texto<T>(valores: T, clave: keyof T & string): string {
  const valor = valores[clave];
  return typeof valor === "string" ? valor : valor == null ? "" : String(valor);
}

function esFechas<T>(categoria: CategoriaFiltro<T>): categoria is FiltroFechas<T> {
  return categoria.tipo === "fechas";
}

/** Las opciones marcadas de una categoría de varias. */
function marcadas<T>(categoria: FiltroOpciones<T>, valores: T): string[] {
  return texto(valores, categoria.clave).split(",").filter(Boolean);
}

function activa<T>(categoria: CategoriaFiltro<T>, valores: T): boolean {
  if (esFechas(categoria)) return Boolean(texto(valores, categoria.clave) || texto(valores, categoria.hasta));
  return texto(valores, categoria.clave) !== (categoria.porDefecto ?? "");
}

function sinFiltro<T>(categoria: CategoriaFiltro<T>): Partial<T> {
  if (esFechas(categoria)) return { [categoria.clave]: "", [categoria.hasta]: "" } as Partial<T>;
  return { [categoria.clave]: categoria.porDefecto ?? "" } as Partial<T>;
}

/**
 * Botón "Filtros" con el número de filtros activos, "Limpiar" a su lado y un menú con buscador donde se ven todas las
 * categorías a la vez, cada una con sus casillas (o su rango de fechas). Cada cambio se aplica al momento; lo elegido
 * se ve marcado en el menú y el número del botón dice cuántas categorías filtran.
 */
export function MenuFiltros<T extends object>({ categorias, valores, onCambiar, etiqueta, onLimpiar, hayOtros = false }: Props<T>) {
  const [abierto, setAbierto] = useState(false);
  const [busqueda, setBusqueda] = useState("");
  const [posicion, setPosicion] = useState<CSSProperties>({});
  const boton = useRef<HTMLButtonElement>(null);
  const menu = useRef<HTMLDivElement>(null);
  const id = useId();

  const activas = categorias.filter((categoria) => activa(categoria, valores));
  const consulta = normalizarBusqueda(busqueda);
  const coincide = (textoOpcion: string) => normalizarBusqueda(textoOpcion).includes(consulta);

  function cerrar() {
    setAbierto(false);
    setBusqueda("");
  }

  function marcar(categoria: FiltroOpciones<T>, valor: string) {
    if (!categoria.varias) {
      onCambiar({ [categoria.clave]: valor } as Partial<T>);
      return;
    }
    const actuales = marcadas(categoria, valores);
    const nuevas = actuales.includes(valor) ? actuales.filter((otro) => otro !== valor) : [...actuales, valor];
    // En el orden de la lista, para que la dirección no dependa del orden en que se marcó
    const ordenadas = categoria.opciones.map((opcion) => opcion.valor).filter((otro) => nuevas.includes(otro));
    onCambiar({ [categoria.clave]: ordenadas.join(",") } as Partial<T>);
  }

  // Debajo del botón, sin salirse de la ventana
  useLayoutEffect(() => {
    if (!abierto || !boton.current) return;
    const caja = boton.current.getBoundingClientRect();
    const top = caja.bottom + 6;
    const left = Math.max(MARGEN, Math.min(caja.left, window.innerWidth - ANCHO - MARGEN));
    setPosicion((actual) => (actual.top === top && actual.left === left ? actual : { top, left }));
  }, [abierto]);

  useEffect(() => {
    if (!abierto) return;
    const alPulsar = (evento: PointerEvent) => {
      const objetivo = evento.target as Node;
      if (!menu.current?.contains(objetivo) && !boton.current?.contains(objetivo)) cerrar();
    };
    // Al desplazar la página el menú se separaría del botón; el desplazamiento dentro del menú no lo cierra
    const alDesplazar = (evento: Event) => {
      if (!menu.current?.contains(evento.target as Node)) cerrar();
    };
    const alTeclear = (evento: KeyboardEvent) => {
      if (evento.key !== "Escape") return;
      cerrar();
      boton.current?.focus();
    };
    document.addEventListener("pointerdown", alPulsar);
    document.addEventListener("keydown", alTeclear);
    window.addEventListener("resize", cerrar);
    window.addEventListener("scroll", alDesplazar, true);
    return () => {
      document.removeEventListener("pointerdown", alPulsar);
      document.removeEventListener("keydown", alTeclear);
      window.removeEventListener("resize", cerrar);
      window.removeEventListener("scroll", alDesplazar, true);
    };
  }, [abierto]);

  // Al buscar, cada categoría muestra solo sus opciones que coinciden (o todas, si coincide su nombre)
  const secciones = categorias
    .map((categoria) => {
      if (esFechas(categoria)) return { categoria, opciones: [] as OpcionFiltro[], visible: !consulta || coincide(categoria.etiqueta) };
      const todas = !consulta || coincide(categoria.etiqueta);
      const opciones = todas ? categoria.opciones : categoria.opciones.filter((opcion) => coincide(opcion.texto));
      return { categoria, opciones, visible: opciones.length > 0 };
    })
    .filter((seccion) => seccion.visible);

  return (
    <div className={estilos.contenedor}>
      <button
        ref={boton}
        type="button"
        className={`${estilos.boton} ${abierto ? estilos.botonAbierto : ""}`}
        aria-haspopup="dialog"
        aria-expanded={abierto}
        aria-controls={abierto ? id : undefined}
        onClick={() => (abierto ? cerrar() : setAbierto(true))}
      >
        <IconoFiltro />
        Filtros
        {activas.length > 0 && (
          <span className={estilos.contador} aria-label={`${activas.length} activos`}>
            {activas.length}
          </span>
        )}
      </button>
      <button
        type="button"
        className={estilos.limpiarBarra}
        disabled={activas.length === 0 && !hayOtros}
        onClick={onLimpiar}
      >
        Limpiar
      </button>

      {abierto &&
        createPortal(
          <div
            ref={menu}
            id={id}
            role="dialog"
            aria-label={etiqueta}
            className={estilos.menu}
            style={{ ...posicion, width: ANCHO }}
          >
            <label className={estilos.buscador}>
              <IconoBuscar tamano={16} />
              <span className="solo-lectores">Buscar filtro</span>
              <input
                autoFocus
                type="search"
                value={busqueda}
                onChange={(evento) => setBusqueda(evento.target.value)}
                placeholder="Buscar filtro…"
              />
            </label>

            <div className={estilos.secciones}>
              {secciones.map(({ categoria, opciones }) => (
                <fieldset key={categoria.clave} className={estilos.seccion}>
                  <legend className={estilos.titulo}>
                    <categoria.Icono tamano={15} />
                    {categoria.etiqueta}
                    {activa(categoria, valores) && (
                      <button type="button" className={estilos.quitarSeccion} onClick={() => onCambiar(sinFiltro(categoria))}>
                        Quitar
                      </button>
                    )}
                  </legend>
                  {esFechas(categoria) ? (
                    <div className={estilos.fechas}>
                      <label>
                        <span>Desde</span>
                        <input
                          type="date"
                          value={texto(valores, categoria.clave)}
                          max={texto(valores, categoria.hasta) || categoria.maximo}
                          onChange={(evento) => onCambiar({ [categoria.clave]: evento.target.value } as Partial<T>)}
                        />
                      </label>
                      <label>
                        <span>Hasta</span>
                        <input
                          type="date"
                          value={texto(valores, categoria.hasta)}
                          min={texto(valores, categoria.clave) || undefined}
                          max={categoria.maximo}
                          onChange={(evento) => onCambiar({ [categoria.hasta]: evento.target.value } as Partial<T>)}
                        />
                      </label>
                    </div>
                  ) : (
                    <div className={estilos.opciones}>
                      {opciones.map((opcion, indice) => {
                        const elegida = categoria.varias
                          ? marcadas(categoria, valores).includes(opcion.valor)
                          : texto(valores, categoria.clave) === opcion.valor;
                        const nuevoGrupo = opcion.grupo && opcion.grupo !== opciones[indice - 1]?.grupo;
                        return (
                          <div key={opcion.valor || "todos"}>
                            {nuevoGrupo && <span className={estilos.grupo}>{opcion.grupo}</span>}
                            <label className={`${estilos.opcion} ${elegida ? estilos.opcionElegida : ""}`}>
                              <input
                                type={categoria.varias ? "checkbox" : "radio"}
                                name={`${id}-${categoria.clave}`}
                                checked={elegida}
                                onChange={() => marcar(categoria, opcion.valor)}
                              />
                              <span className={categoria.varias ? estilos.casilla : estilos.circulo} aria-hidden="true" />
                              <span className={estilos.textoOpcion}>{opcion.texto}</span>
                            </label>
                          </div>
                        );
                      })}
                    </div>
                  )}
                </fieldset>
              ))}
              {secciones.length === 0 && <p className={estilos.vacio}>Sin coincidencias.</p>}
            </div>

            {activas.length > 0 && (
              <button
                type="button"
                className={estilos.limpiar}
                onClick={() => onCambiar(Object.assign({}, ...activas.map((opcion) => sinFiltro(opcion))))}
              >
                Quitar todos los filtros
              </button>
            )}
          </div>,
          document.body,
        )}
    </div>
  );
}
