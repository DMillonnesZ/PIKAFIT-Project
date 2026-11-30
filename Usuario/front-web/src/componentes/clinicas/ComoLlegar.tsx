import { useCallback, useId, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoAuto, IconoBus, IconoCaminar, IconoEnlaceExterno, IconoIndicacion } from "@/componentes/ui/Iconos";
import { GOOGLE_MAPAS_LLAVE } from "@/config/env";
import { googleRechazoLaLlave } from "@/utils/googleMapas";
import type { Indicacion, ComoLlegar as Ruta, ModoViaje } from "@/tipos/clinicas";
import { MapaGoogle } from "./MapaGoogle";
import { MapaRuta } from "./MapaRuta";
import estilos from "./ComoLlegar.module.css";

const ICONOS: Record<ModoViaje, typeof IconoAuto> = { auto: IconoAuto, transporte: IconoBus, pie: IconoCaminar };
/** Indicaciones que se ven de entrada; el resto aparece al tocar los tres puntos. */
const VISIBLES = 4;

interface Props {
  ruta: Ruta | null;
  /** Mensaje del back cuando no hay ruta (sin ubicación ni sede, o la clínica sin punto en el mapa). */
  problema: string | null;
  /** Enlace de Google Maps del detalle, para cuando no hay ruta. */
  mapaUrl: string;
  enVivo: { latitud: number; longitud: number } | null;
  onReintentar: () => void;
}

/** "Cómo llegar": mapa con la ruta, en auto / transporte público / a pie, indicaciones y Google Maps. */
export function ComoLlegar({ ruta, problema, mapaUrl, enVivo, onReintentar }: Props) {
  const [elegido, setElegido] = useState<ModoViaje | null>(null);
  // Con llave, el mapa es de Google; si Google no carga o rechaza la llave, queda el otro mapa
  const [conGoogle, setConGoogle] = useState(Boolean(GOOGLE_MAPAS_LLAVE) && !googleRechazoLaLlave());
  const sinGoogle = useCallback(() => setConGoogle(false), []);
  const [todas, setTodas] = useState(false);

  const porDefecto = ruta?.opciones.find((opcion) => opcion.disponible)?.modo ?? "auto";
  const modo = elegido ?? porDefecto;
  const opcion = ruta?.opciones.find((o) => o.modo === modo) ?? ruta?.opciones[0];

  return (
    <section className={estilos.panel} aria-labelledby="titulo-como-llegar">
      <header>
        <h2 id="titulo-como-llegar" className={estilos.titulo}>
          Cómo llegar
        </h2>
        <p className={estilos.subtitulo}>Consulta la ruta, el tiempo estimado y las opciones de transporte.</p>
      </header>

      {!ruta && !problema && <div className={estilos.cargando} aria-busy="true" aria-label="Calculando la ruta" />}

      {problema && (
        <div className={estilos.problema}>
          <Alerta tipo="aviso">
            <span>{problema}</span>
          </Alerta>
          <div className={estilos.problemaAcciones}>
            <a className={estilos.maps} href={mapaUrl} target="_blank" rel="noopener noreferrer">
              <IconoEnlaceExterno />
              Abrir en Google Maps
            </a>
            <Boton variante="enlace" onClick={onReintentar}>
              Reintentar
            </Boton>
          </div>
        </div>
      )}

      {ruta && opcion && (
        <>
          <div className={estilos.mapa}>
            {conGoogle ? (
              <MapaGoogle
                desde={ruta.desde}
                hasta={ruta.hasta}
                origen={ruta.origen}
                trazo={opcion.trazo}
                enVivo={ruta.origen === "ubicacion" ? enVivo : null}
                onFalla={sinGoogle}
              />
            ) : (
              <MapaRuta
                desde={ruta.desde}
                hasta={ruta.hasta}
                origen={ruta.origen}
                trazo={opcion.trazo}
                enVivo={ruta.origen === "ubicacion" ? enVivo : null}
              />
            )}
          </div>

          <div className={estilos.modos} role="tablist" aria-label="Cómo quieres ir">
            {ruta.opciones.map((o) => {
              const Icono = ICONOS[o.modo] ?? IconoAuto;
              return (
                <button
                  key={o.modo}
                  type="button"
                  role="tab"
                  aria-selected={o.modo === opcion.modo}
                  className={estilos.modo}
                  onClick={() => {
                    setElegido(o.modo);
                    setTodas(false);
                  }}
                >
                  <Icono />
                  <span className={estilos.modoNombre}>{o.nombre}</span>
                  <span className={estilos.modoDato}>
                    {o.disponible ? `${o.duracion_texto} · ${o.distancia_texto}` : "En Google Maps"}
                  </span>
                </button>
              );
            })}
          </div>

          <p className={estilos.nota}>{ruta.mensaje}</p>

          <div role="tabpanel" className={estilos.indicaciones}>
            <h3>Indicaciones</h3>
            {opcion.disponible ? (
              <Indicaciones pasos={opcion.indicaciones} todas={todas} onAlternar={() => setTodas((antes) => !antes)} />
            ) : (
              <p className={estilos.sinRuta}>{opcion.mensaje}</p>
            )}
          </div>

          <a className={estilos.maps} href={opcion.mapa_url} target="_blank" rel="noopener noreferrer">
            <IconoEnlaceExterno />
            Abrir en Google Maps
          </a>
        </>
      )}
    </section>
  );
}

interface PropsIndicaciones {
  pasos: Indicacion[];
  todas: boolean;
  onAlternar: () => void;
}

/** Las primeras indicaciones a la vista; el resto se despliega hacia abajo con los tres puntos. */
function Indicaciones({ pasos, todas, onAlternar }: PropsIndicaciones) {
  const primeras = pasos.slice(0, VISIBLES);
  const resto = pasos.slice(VISIBLES);
  const idResto = useId();
  const paso = (indicacion: Indicacion, indice: number) => (
    <li key={`${indice}-${indicacion.texto}`}>
      <span className={estilos.pasoIcono} aria-hidden="true">
        <IconoIndicacion icono={indicacion.icono} tamano={18} />
      </span>
      <span className={estilos.pasoTexto}>{indicacion.texto}</span>
      {indicacion.distancia_texto && <span className={estilos.pasoDistancia}>{indicacion.distancia_texto}</span>}
    </li>
  );

  return (
    <>
      <ol className={resto.length > 0 ? estilos.conMas : undefined}>{primeras.map(paso)}</ol>
      {resto.length > 0 && (
        <>
          <div id={idResto} className={`${estilos.resto} ${todas ? estilos.restoAbierto : ""}`} inert={!todas}>
            <ol>{resto.map((indicacion, indice) => paso(indicacion, indice + VISIBLES))}</ol>
          </div>
          <button
            type="button"
            className={estilos.verMas}
            aria-expanded={todas}
            aria-controls={idResto}
            onClick={onAlternar}
          >
            <span className={`${estilos.puntos} ${todas ? estilos.puntosAbiertos : ""}`} aria-hidden="true">
              <span />
              <span />
              <span />
            </span>
            {todas ? "Ver menos" : `Ver ${resto.length} ${resto.length === 1 ? "indicación más" : "indicaciones más"}`}
          </button>
        </>
      )}
    </>
  );
}
