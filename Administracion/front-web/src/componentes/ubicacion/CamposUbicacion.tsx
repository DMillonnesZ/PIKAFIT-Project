import { useEffect, useRef, useState } from "react";
import { CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { BuscadorLugares } from "@/componentes/sedes/BuscadorLugares";
import { MapaUbicacion } from "@/componentes/sedes/MapaUbicacion";
import { Alerta } from "@/componentes/ui/Alerta";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoUbicacion } from "@/componentes/ui/Iconos";
import { GOOGLE_MAPS_API_KEY } from "@/config/env";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { Departamento } from "@/tipos/sedes";
import { direccionDelPunto, ubicarDireccion, type Coordenadas, type LugarEncontrado } from "@/utils/googleMaps";
import { reconocerUbigeo } from "@/utils/ubigeo";
import estilos from "./CamposUbicacion.module.css";

/** Dirección de una sede o clínica: textos, ubigeo y el punto del mapa (opcional). */
export interface DatosUbicacion {
  direccion: string;
  departamento: string;
  provincia: string;
  distrito: string;
  latitud: number | null;
  longitud: number | null;
}

type CampoUbicacion = "direccion" | "departamento" | "provincia" | "distrito" | "ubicacion";

interface Props {
  valor: DatosUbicacion;
  onCambiar: (cambios: Partial<DatosUbicacion>) => void;
  errores: Partial<Record<CampoUbicacion, string | undefined>>;
  /** Edición con el punto ya guardado: salir del campo sin cambiar la dirección no mueve el pin. */
  yaUbicada: boolean;
  /** Texto para el lector de pantalla: "Ubicación de la sede". */
  tituloMapa: string;
}

const comoOpciones = (nombres: readonly string[]) => nombres.map((nombre) => ({ valor: nombre, texto: nombre }));

/** Texto que se busca en el mapa: "Av. Larco 345, Miraflores, Lima, Lima, Perú". */
function consultaDe({ direccion, distrito, provincia, departamento }: DatosUbicacion): string {
  return [direccion, distrito, provincia, departamento, "Perú"]
    .map((parte) => parte.trim())
    .filter(Boolean)
    .join(", ");
}

/** Mensaje cuando falla una búsqueda en el mapa (sin detalles técnicos: esos quedan en la consola). */
function mensajeMapa(error: unknown): string {
  console.warn("Búsqueda en el mapa", error);
  return "No se pudo completar la búsqueda. Inténtalo de nuevo o marca el punto en el mapa.";
}

/**
 * Ubicación con listas de departamento, provincia y distrito (catálogo del back), la dirección escrita y el mapa:
 * la dirección se marca sola al salir del campo, se puede buscar un lugar o marcar el punto a mano.
 * La usan Sedes y Clínicas.
 */
export function CamposUbicacion({ valor, onCambiar, errores, yaUbicada, tituloMapa }: Props) {
  const [catalogo, setCatalogo] = useState<Departamento[] | null>(null);
  const [errorCatalogo, setErrorCatalogo] = useState(false);
  const [intentoCatalogo, setIntentoCatalogo] = useState(0);
  const [lugarPunto, setLugarPunto] = useState<LugarEncontrado | null>(null);
  const [avisoMapa, setAvisoMapa] = useState<string | null>(null);
  const [ubicando, setUbicando] = useState(false);
  const actual = useRef(valor);
  // Última dirección ubicada en el mapa: no se vuelve a buscar si no cambió
  const ultimaUbicada = useRef(yaUbicada ? consultaDe(valor) : "");

  useEffect(() => {
    actual.current = valor;
  });

  useEffect(() => {
    let vigente = true;
    sedesServicio
      .ubigeo()
      .then((departamentos) => {
        if (vigente) setCatalogo(departamentos);
      })
      .catch((e: unknown) => {
        if (vigente && !esCancelacion(e)) setErrorCatalogo(true);
      });
    return () => {
      vigente = false;
    };
  }, [intentoCatalogo]);

  const departamentoElegido = catalogo?.find((departamento) => departamento.nombre === valor.departamento);
  const provinciaElegida = departamentoElegido?.provincias.find((provincia) => provincia.nombre === valor.provincia);
  const posicion: Coordenadas | null =
    valor.latitud !== null && valor.longitud !== null ? { lat: valor.latitud, lng: valor.longitud } : null;

  function cambiarPunto(punto: Coordenadas | null) {
    onCambiar({ latitud: punto?.lat ?? null, longitud: punto?.lng ?? null });
    if (!punto) setLugarPunto(null);
  }

  /** Pasa la dirección del mapa al formulario: calle y número, y el ubigeo si lo reconoce en el catálogo. */
  function usarDireccion(lugar: LugarEncontrado) {
    const ubigeo = catalogo ? reconocerUbigeo(lugar.componentes, catalogo) : null;
    const cambios = { direccion: lugar.direccion.slice(0, 150), ...(ubigeo ?? {}) };
    ultimaUbicada.current = consultaDe({ ...actual.current, ...cambios }); // ya está en el mapa
    onCambiar(cambios);
    setLugarPunto(null);
  }

  /** Si la dirección está vacía se llena sola; si ya se escribió una, se propone la del punto. */
  function ofrecerDireccion(lugar: LugarEncontrado | null) {
    if (!lugar) setLugarPunto(null);
    else if (!actual.current.direccion.trim()) usarDireccion(lugar);
    else setLugarPunto(lugar.direccion === actual.current.direccion.trim() ? null : lugar);
  }

  /** Clic o arrastre en el mapa: guarda el punto y, si se puede, busca su dirección. */
  async function marcarEnMapa(punto: Coordenadas) {
    ultimaUbicada.current = consultaDe(actual.current); // el punto a mano manda hasta que cambie la dirección
    cambiarPunto(punto);
    setAvisoMapa(null);
    if (!GOOGLE_MAPS_API_KEY) return;
    try {
      ofrecerDireccion(await direccionDelPunto(GOOGLE_MAPS_API_KEY, punto));
    } catch {
      // Leer la dirección del punto es solo una ayuda: el punto ya quedó marcado
    }
  }

  function elegirLugar(lugar: LugarEncontrado) {
    ultimaUbicada.current = consultaDe(actual.current);
    setAvisoMapa(null);
    cambiarPunto(lugar.coordenadas);
    ofrecerDireccion(lugar);
  }

  /** La dirección escrita se marca sola al salir del campo o al elegir el distrito (si cambió). */
  async function ubicarEscrita(partes: DatosUbicacion) {
    const consulta = consultaDe(partes);
    if (!GOOGLE_MAPS_API_KEY || !partes.direccion.trim() || consulta === ultimaUbicada.current) return;
    ultimaUbicada.current = consulta;
    setUbicando(true);
    setAvisoMapa(null);
    try {
      const lugar = await ubicarDireccion(GOOGLE_MAPS_API_KEY, consulta);
      if (!lugar) {
        setAvisoMapa("No encontramos esa dirección en el mapa. Búscala en la barra o marca el punto.");
        return;
      }
      cambiarPunto(lugar.coordenadas);
      setLugarPunto(null);
      // Si aún no se eligió el distrito, se completa con el que reconoce el mapa
      const ubigeo = catalogo && !partes.distrito ? reconocerUbigeo(lugar.componentes, catalogo) : null;
      if (ubigeo) onCambiar(ubigeo);
    } catch (e) {
      ultimaUbicada.current = ""; // falló: al volver a salir del campo se intenta de nuevo
      setAvisoMapa(mensajeMapa(e));
    } finally {
      setUbicando(false);
    }
  }

  const vacio = catalogo ? "Elige…" : "Cargando…";

  return (
    <>
      {errorCatalogo && (
        <Alerta>
          No se pudo cargar la lista de departamentos, provincias y distritos.{" "}
          <button
            type="button"
            className={estilos.enlace}
            onClick={() => {
              setErrorCatalogo(false);
              setIntentoCatalogo((intento) => intento + 1);
            }}
          >
            Reintentar
          </button>
        </Alerta>
      )}
      <div className={estilos.fila3}>
        <CampoSeleccion
          etiqueta="Departamento"
          valor={valor.departamento}
          onCambiar={(departamento) => onCambiar({ departamento, provincia: "", distrito: "" })}
          opciones={comoOpciones(catalogo?.map((departamento) => departamento.nombre) ?? [])}
          vacio={vacio}
          deshabilitado={!catalogo}
          error={errores.departamento}
        />
        <CampoSeleccion
          etiqueta="Provincia"
          valor={valor.provincia}
          onCambiar={(provincia) => onCambiar({ provincia, distrito: "" })}
          opciones={comoOpciones(departamentoElegido?.provincias.map((provincia) => provincia.nombre) ?? [])}
          vacio={vacio}
          deshabilitado={!departamentoElegido}
          error={errores.provincia}
        />
        <CampoSeleccion
          etiqueta="Distrito"
          valor={valor.distrito}
          onCambiar={(distrito) => {
            onCambiar({ distrito });
            void ubicarEscrita({ ...actual.current, distrito });
          }}
          opciones={comoOpciones(provinciaElegida?.distritos ?? [])}
          vacio={vacio}
          deshabilitado={!provinciaElegida}
          error={errores.distrito}
        />
      </div>
      <CampoTexto
        etiqueta="Dirección (calle, número, referencia)"
        valor={valor.direccion}
        onCambiar={(direccion) => onCambiar({ direccion })}
        onSalir={() => void ubicarEscrita(actual.current)}
        autoComplete="off"
        error={errores.direccion}
      />

      <div className={estilos.mapa}>
        <div className={estilos.cabeceraMapa}>
          <span className={estilos.etiqueta}>Ubicación en el mapa</span>
          <div className={estilos.accionesMapa}>
            {ubicando && <span className={estilos.aviso}>Ubicando la dirección…</span>}
            {posicion && (
              <button type="button" className={estilos.enlace} onClick={() => cambiarPunto(null)}>
                Quitar ubicación
              </button>
            )}
          </div>
        </div>
        {GOOGLE_MAPS_API_KEY && (
          <BuscadorLugares
            cerca={posicion ?? undefined}
            onElegir={elegirLugar}
            onError={(e) => setAvisoMapa(mensajeMapa(e))}
          />
        )}
        <MapaUbicacion posicion={posicion} onCambiar={(punto) => void marcarEnMapa(punto)} titulo={tituloMapa} />
        {lugarPunto && (
          <div className={estilos.propuesta} role="status">
            <IconoUbicacion tamano={18} />
            <p>
              <small>Dirección del punto marcado</small>
              {lugarPunto.completa}
            </p>
            <button type="button" onClick={() => usarDireccion(lugarPunto)}>
              Usar esta dirección
            </button>
          </div>
        )}
        {avisoMapa && <p className={estilos.aviso}>{avisoMapa}</p>}
        {errores.ubicacion && <p className={estilos.error}>{errores.ubicacion}</p>}
      </div>
    </>
  );
}
