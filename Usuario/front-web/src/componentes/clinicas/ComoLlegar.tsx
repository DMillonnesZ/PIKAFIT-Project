import { useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoAuto, IconoBus, IconoCaminar, IconoEnlaceExterno, IconoIndicacion } from "@/componentes/ui/Iconos";
import type { ComoLlegar as Ruta, ModoViaje } from "@/tipos/clinicas";
import { MapaRuta } from "./MapaRuta";
import estilos from "./ComoLlegar.module.css";

const ICONOS: Record<ModoViaje, typeof IconoAuto> = { auto: IconoAuto, transporte: IconoBus, pie: IconoCaminar };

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
            <MapaRuta
              desde={ruta.desde}
              hasta={ruta.hasta}
              origen={ruta.origen}
              trazo={opcion.trazo}
              enVivo={ruta.origen === "ubicacion" ? enVivo : null}
            />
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
                  onClick={() => setElegido(o.modo)}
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
              <ol>
                {opcion.indicaciones.map((paso, indice) => (
                  <li key={`${indice}-${paso.texto}`}>
                    <span className={estilos.pasoIcono} aria-hidden="true">
                      <IconoIndicacion icono={paso.icono} tamano={18} />
                    </span>
                    <span className={estilos.pasoTexto}>{paso.texto}</span>
                    {paso.distancia_texto && <span className={estilos.pasoDistancia}>{paso.distancia_texto}</span>}
                  </li>
                ))}
              </ol>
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
