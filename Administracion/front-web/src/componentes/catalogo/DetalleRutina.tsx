import { useEffect, useState } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoEstrella } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { rutinasServicio } from "@/servicios/rutinasServicio";
import type { PedidoVideo, Rutina } from "@/tipos/rutinas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { ControlMedio } from "./ControlMedio";
import estilos from "./DetalleRutina.module.css";
import { MedioEjercicio } from "./MedioEjercicio";

interface Props {
  rutina: Rutina;
  puedeDestacar: boolean;
  /** El back tiene configurado el generador de videos. */
  generacionIa: boolean;
  maximoMb: number;
  onEditar: (rutina: Rutina) => void;
  onEliminar: (rutina: Rutina) => void;
  /** Cada cambio confirmado por el back (para recargar la grilla). */
  onCambiado: () => void;
  onCerrar: () => void;
}

const CONSULTA_MS = 5000;
const PORTADA = "portada"; // clave de las acciones de la portada (las de los ejercicios usan la suya)

/**
 * Detalle de una rutina con su portada y cada ejercicio con su GIF o video. Quien puede cambiarla sube o quita el
 * archivo de la portada o de cada ejercicio o lo pide a la IA; mientras se genera, se consulta la rutina cada pocos
 * segundos hasta que llega.
 */
export function DetalleRutina({
  rutina: inicial,
  puedeDestacar,
  generacionIa,
  maximoMb,
  onEditar,
  onEliminar,
  onCambiado,
  onCerrar,
}: Props) {
  const [rutina, setRutina] = useState(inicial);
  const [ocupado, setOcupado] = useState<string | null>(null);
  const [error, setError] = useState<{ clave: string; mensaje: string } | null>(null);

  // Datos al día al abrir (los videos con IA que terminaron se recogen aquí)
  useEffect(() => {
    const control = new AbortController();
    rutinasServicio
      .obtener(inicial.identificador, { signal: control.signal })
      .then(setRutina)
      .catch(() => undefined);
    return () => control.abort();
  }, [inicial.identificador]);

  // Mientras un video se genera, se vuelve a consultar
  useEffect(() => {
    if (!rutina.generando) return;
    const control = new AbortController();
    const espera = window.setTimeout(() => {
      rutinasServicio
        .obtener(rutina.identificador, { signal: control.signal })
        .then((nueva) => {
          setRutina(nueva);
          if (!nueva.generando) onCambiado();
        })
        .catch((e: unknown) => {
          if (!esCancelacion(e)) setRutina((actual) => ({ ...actual })); // reintenta en la próxima vuelta
        });
    }, CONSULTA_MS);
    return () => {
      window.clearTimeout(espera);
      control.abort();
    };
  }, [rutina, onCambiado]);

  async function ejecutar(clave: string, accion: () => Promise<Rutina>) {
    setOcupado(clave);
    setError(null);
    try {
      setRutina(await accion());
      onCambiado();
      return true;
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError({
        clave,
        mensaje:
          errorApi.errorDe("medio") ??
          errorApi.errorDe("indicaciones") ??
          mensajeParaMostrar(errorApi),
      });
      return false;
    } finally {
      setOcupado(null);
    }
  }

  /** Acciones del GIF o video de la portada (clave null) o de un ejercicio. */
  function controles(clave: string | null) {
    const id = clave ?? PORTADA;
    return {
      cargando: ocupado === id,
      bloqueado: ocupado !== null && ocupado !== id,
      error: error?.clave === id ? error.mensaje : undefined,
      generacionIa,
      maximoMb,
      onSubir: (archivo: File) =>
        void ejecutar(id, () =>
          clave === null
            ? rutinasServicio.subirPortada(rutina.identificador, archivo)
            : rutinasServicio.subirMedio(rutina.identificador, clave, archivo),
        ),
      onQuitar: () =>
        void ejecutar(id, () =>
          clave === null
            ? rutinasServicio.quitarPortada(rutina.identificador)
            : rutinasServicio.quitarMedio(rutina.identificador, clave),
        ),
      onGenerar: (pedido: PedidoVideo) =>
        ejecutar(id, () =>
          clave === null
            ? rutinasServicio.generarPortada(rutina.identificador, pedido)
            : rutinasServicio.generarMedio(rutina.identificador, clave, pedido),
        ),
    };
  }

  const destacar = () =>
    void ejecutar("destacada", () =>
      rutinasServicio.destacar(rutina.identificador, !rutina.destacada),
    );

  return (
    <PanelLateral
      titulo={rutina.nombre}
      descripcion={[rutina.sede?.nombre, `${rutina.duracion_minutos} min`, rutina.nivel_texto]
        .filter(Boolean)
        .join(" · ")}
      bloqueado={ocupado !== null}
      onCerrar={onCerrar}
      pie={
        <>
          {rutina.editable && (
            <Boton
              variante="discreto"
              onClick={() => onEliminar(rutina)}
              deshabilitado={ocupado !== null}
            >
              Eliminar
            </Boton>
          )}
          {puedeDestacar && (
            <button
              type="button"
              className={estilos.destacar}
              onClick={destacar}
              disabled={ocupado !== null}
            >
              <IconoEstrella tamano={14} />
              {rutina.destacada ? "Quitar de destacadas" : "Destacar"}
            </button>
          )}
          {rutina.editable && (
            <Boton
              tamano="compacto"
              onClick={() => onEditar(rutina)}
              deshabilitado={ocupado !== null}
            >
              Editar
            </Boton>
          )}
        </>
      }
    >
      <div className={estilos.contenido}>
        <div className={estilos.portada}>
          <MedioEjercicio
            medio={rutina.portada}
            nombre={rutina.nombre}
            conEtiqueta
            tamanoIcono={48}
          />
          {rutina.portada_rutina.generando && (
            <span className={estilos.generando}>
              <span className={`${estilos.giro} anim-girar`} aria-hidden="true" />
            </span>
          )}
        </div>
        {rutina.editable && (
          <section className={estilos.bloquePortada} aria-label="Portada de la rutina">
            <p className={estilos.nombre}>Portada de la rutina</p>
            <p className={estilos.detalle}>
              {rutina.portada_rutina.medio
                ? "Tiene su propia foto, GIF o video."
                : "Sin portada propia: se muestra la del primer ejercicio."}
            </p>
            <ControlMedio
              nombre="la portada"
              medio={rutina.portada_rutina.medio}
              generando={rutina.portada_rutina.generando}
              errorGeneracion={rutina.portada_rutina.error_generacion}
              conFoto={rutina.ejercicios[0]?.maquina?.con_foto ?? false}
              personaInicial="mujer"
              {...controles(null)}
            />
          </section>
        )}
        <div className={estilos.etiquetas}>
          <span className={estilos.objetivo}>{rutina.objetivo_texto}</span>
          {rutina.destacada && (
            <span className={estilos.etiqueta}>
              <IconoEstrella tamano={12} /> Destacada
            </span>
          )}
          {rutina.mia && <span className={estilos.etiqueta}>Subida por ti</span>}
        </div>
        {rutina.descripcion && <p className={estilos.descripcion}>{rutina.descripcion}</p>}
        {error?.clave === "destacada" && <Alerta>{error.mensaje}</Alerta>}

        <h3 className={estilos.subtitulo}>Ejercicios ({rutina.ejercicios.length})</h3>
        <ol className={estilos.ejercicios}>
          {rutina.ejercicios.map((ejercicio, i) => (
            <li key={ejercicio.clave} className={estilos.ejercicio}>
              <div className={estilos.miniatura}>
                <MedioEjercicio
                  medio={ejercicio.medio}
                  nombre={ejercicio.nombre}
                  conEtiqueta
                  tamanoIcono={28}
                />
                {ejercicio.generando && (
                  <span className={estilos.generando}>
                    <span className={`${estilos.giro} anim-girar`} aria-hidden="true" />
                  </span>
                )}
              </div>
              <div className={estilos.datos}>
                <p className={estilos.nombre}>
                  {i + 1}. {ejercicio.nombre}
                </p>
                <p className={estilos.detalle}>
                  {ejercicio.maquina
                    ? `${ejercicio.maquina.nombre}${ejercicio.maquina.disponible ? "" : ` · ${ejercicio.maquina.estado_texto}`}`
                    : "Máquina dada de baja"}
                </p>
                <p className={estilos.detalle}>
                  {ejercicio.series} × {ejercicio.repeticiones} · descanso{" "}
                  {ejercicio.descanso_segundos} s
                </p>
                {rutina.editable ? (
                  <ControlMedio
                    nombre={ejercicio.nombre}
                    medio={ejercicio.medio}
                    generando={ejercicio.generando}
                    errorGeneracion={ejercicio.error_generacion}
                    conFoto={ejercicio.maquina?.con_foto ?? false}
                    personaInicial={i % 2 === 0 ? "mujer" : "hombre"}
                    {...controles(ejercicio.clave)}
                  />
                ) : (
                  ejercicio.generando && (
                    <p className={estilos.estado}>Generando el video con IA…</p>
                  )
                )}
              </div>
            </li>
          ))}
        </ol>
      </div>
    </PanelLateral>
  );
}
