import { useEffect, useId, useRef, useState } from "react";
import { IconoBuscar } from "@/componentes/ui/Iconos";
import { GOOGLE_MAPS_API_KEY } from "@/config/env";
import { sugerirLugares, type Coordenadas, type LugarEncontrado, type Sugerencia } from "@/utils/googleMaps";
import estilos from "./BuscadorLugares.module.css";

interface Props {
  /** Las sugerencias cercanas a este punto salen primero. */
  cerca?: Coordenadas;
  onElegir: (lugar: LugarEncontrado) => void;
  /** Mensaje cuando Google falla (clave sin permiso, sin internet). */
  onError: (error: unknown) => void;
}

const ESPERA_MS = 300; // no se pregunta a Google por cada tecla
const MINIMO = 3;

/**
 * Barra para buscar un lugar o dirección del Perú (Google Places) y marcarlo en el mapa.
 * Lista accesible: flechas para moverse, Enter para elegir y Esc para cerrar.
 */
export function BuscadorLugares({ cerca, onElegir, onError }: Props) {
  const [texto, setTexto] = useState("");
  const [sugerencias, setSugerencias] = useState<Sugerencia[]>([]);
  const [activa, setActiva] = useState(-1);
  const [abierta, setAbierta] = useState(false);
  const [buscando, setBuscando] = useState(false);
  const [eligiendo, setEligiendo] = useState(false);
  const ultimaConsulta = useRef(0);
  const alError = useRef(onError);
  const id = useId();

  useEffect(() => {
    alError.current = onError;
  });

  useEffect(() => {
    const consulta = texto.trim();
    if (!GOOGLE_MAPS_API_KEY || consulta.length < MINIMO) return;
    const numero = ++ultimaConsulta.current;
    const espera = window.setTimeout(() => {
      setBuscando(true);
      sugerirLugares(GOOGLE_MAPS_API_KEY as string, consulta, cerca)
        .then((encontradas) => {
          if (numero !== ultimaConsulta.current) return; // llegó tarde: ya se escribió otra cosa
          setSugerencias(encontradas);
          setActiva(-1);
        })
        .catch((error: unknown) => {
          if (numero === ultimaConsulta.current) alError.current(error);
        })
        .finally(() => {
          if (numero === ultimaConsulta.current) setBuscando(false);
        });
    }, ESPERA_MS);
    return () => window.clearTimeout(espera);
    // La cercanía solo ordena: cambiarla no vuelve a buscar
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [texto]);

  async function elegir(sugerencia: Sugerencia) {
    setAbierta(false);
    setEligiendo(true);
    try {
      onElegir(await sugerencia.elegir());
      setTexto("");
      setSugerencias([]);
    } catch (error) {
      onError(error);
    } finally {
      setEligiendo(false);
    }
  }

  const visibles = texto.trim().length >= MINIMO ? sugerencias : [];
  const mostrarLista = abierta && visibles.length > 0;

  return (
    <div className={estilos.buscador}>
      <label className={`${estilos.caja} ${eligiendo ? estilos.ocupada : ""}`}>
        <IconoBuscar />
        <span className="solo-lectores">Buscar un lugar o dirección</span>
        <input
          type="search"
          role="combobox"
          aria-expanded={mostrarLista}
          aria-controls={`${id}-lista`}
          aria-autocomplete="list"
          aria-activedescendant={activa >= 0 ? `${id}-${activa}` : undefined}
          value={texto}
          disabled={!GOOGLE_MAPS_API_KEY || eligiendo}
          placeholder={eligiendo ? "Ubicando…" : "Busca la sede en el mapa: dirección, lugar o referencia…"}
          autoComplete="off"
          onChange={(evento) => {
            setTexto(evento.target.value);
            setAbierta(true);
          }}
          onFocus={() => setAbierta(true)}
          onBlur={() => window.setTimeout(() => setAbierta(false), 150)}
          onKeyDown={(evento) => {
            if (evento.key === "ArrowDown" && visibles.length) {
              evento.preventDefault();
              setAbierta(true);
              setActiva((actual) => (actual + 1) % visibles.length);
            } else if (evento.key === "ArrowUp" && visibles.length) {
              evento.preventDefault();
              setActiva((actual) => (actual <= 0 ? visibles.length - 1 : actual - 1));
            } else if (evento.key === "Enter") {
              evento.preventDefault(); // no envía el formulario de la sede
              const sugerencia = visibles[activa >= 0 ? activa : 0];
              if (sugerencia) void elegir(sugerencia);
            } else if (evento.key === "Escape" && mostrarLista) {
              evento.preventDefault();
              evento.stopPropagation(); // cierra la lista, no el panel
              setAbierta(false);
            }
          }}
        />
        {(buscando || eligiendo) && <span className={`${estilos.spinner} anim-girar`} aria-hidden="true" />}
      </label>
      {mostrarLista && (
        <ul id={`${id}-lista`} role="listbox" className={estilos.lista}>
          {visibles.map((sugerencia, indice) => (
            <li
              key={`${sugerencia.principal}-${sugerencia.secundario}`}
              id={`${id}-${indice}`}
              role="option"
              aria-selected={indice === activa}
              className={`${estilos.opcion} ${indice === activa ? estilos.activa : ""}`}
              onMouseDown={(evento) => evento.preventDefault()} // el input no pierde el foco antes del clic
              onClick={() => void elegir(sugerencia)}
            >
              <span className={estilos.principal}>{sugerencia.principal}</span>
              {sugerencia.secundario && <span className={estilos.secundario}>{sugerencia.secundario}</span>}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
