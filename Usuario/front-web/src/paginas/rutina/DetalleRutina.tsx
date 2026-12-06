import { useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { Alerta } from "@/componentes/ui/Alerta";
import { IconoCerrar, IconoCheck, IconoPesa, IconoReloj } from "@/componentes/ui/Iconos";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { iaServicio } from "@/servicios/iaServicio";
import type { RutinaDetalle, TipoMedio } from "@/tipos/ia";
import estilos from "./DetalleRutina.module.css";

/** Foto, GIF o video: los videos se reproducen solos, sin sonido y en bucle. */
function Medio({ url, tipo, alt }: { url: string; tipo?: TipoMedio; alt: string }) {
  return tipo === "video" ? (
    <video src={url} muted loop autoPlay playsInline aria-label={alt} />
  ) : (
    <img src={url} alt={alt} loading="lazy" />
  );
}

/**
 * Una rutina del catálogo del gimnasio con sus ejercicios (cada uno con su máquina, series, repeticiones y descanso) y lo
 * que dijo la IA de ella. Se abre encima de toda la pantalla (en el body, fuera de las animaciones de la página) y se
 * cierra con la X, con Escape o tocando fuera.
 */
export function DetalleRutina({ codigo, alCerrar }: { codigo: string; alCerrar: () => void }) {
  const [rutina, setRutina] = useState<RutinaDetalle | null>(null);
  const [error, setError] = useState("");
  const cerrar = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const controlador = new AbortController();
    iaServicio
      .rutina(codigo, { signal: controlador.signal })
      .then(setRutina)
      .catch((causa: unknown) => {
        if (!esCancelacion(causa)) setError(ErrorApi.desde(causa).message);
      });
    return () => controlador.abort();
  }, [codigo]);

  // Escape cierra; la página de atrás no se desplaza mientras está abierta
  useEffect(() => {
    cerrar.current?.focus();
    const alPresionar = (evento: KeyboardEvent) => {
      if (evento.key === "Escape") alCerrar();
    };
    const desplazamiento = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    document.addEventListener("keydown", alPresionar);
    return () => {
      document.body.style.overflow = desplazamiento;
      document.removeEventListener("keydown", alPresionar);
    };
  }, [alCerrar]);

  return createPortal(
    <div className={estilos.fondo} onClick={(evento) => evento.target === evento.currentTarget && alCerrar()}>
      <section
        className={`${estilos.panel} anim-entrar-arriba`}
        role="dialog"
        aria-modal="true"
        aria-label={rutina?.nombre ?? "Rutina"}
      >
        <button ref={cerrar} type="button" className={estilos.cerrar} onClick={alCerrar} aria-label="Cerrar">
          <IconoCerrar tamano={18} />
        </button>

        {error && (
          <div className={estilos.cuerpo}>
            <Alerta>{error}</Alerta>
          </div>
        )}
        {!rutina && !error && <p className={estilos.cargando}>Cargando la rutina…</p>}

        {rutina && (
          <>
            <div className={estilos.portada}>
              {rutina.portada_url ? (
                <Medio url={rutina.portada_url} tipo={rutina.portada_tipo} alt="" />
              ) : (
                <span className={estilos.inicial} aria-hidden="true">
                  {rutina.nombre.charAt(0)}
                </span>
              )}
            </div>

            <div className={estilos.cuerpo}>
              <header>
                <h2>{rutina.nombre}</h2>
                <p className={estilos.datos}>
                  <span>{rutina.objetivo_texto}</span>
                  <span>{rutina.nivel_texto}</span>
                  <span>
                    <IconoReloj tamano={13} /> {rutina.duracion_minutos} min
                  </span>
                  <span>
                    {rutina.ejercicios.length} {rutina.ejercicios.length === 1 ? "ejercicio" : "ejercicios"}
                  </span>
                </p>
                {rutina.descripcion && <p className={estilos.descripcion}>{rutina.descripcion}</p>}
              </header>

              {rutina.estado === "recomendada" && (
                <div className={estilos.ia}>
                  <IconoCheck tamano={16} />
                  <p>
                    <strong>Recomendada para ti</strong>
                    {rutina.motivo}
                  </p>
                </div>
              )}

              <ol className={estilos.ejercicios}>
                {rutina.ejercicios.map((ejercicio, indice) => {
                  const imagen = ejercicio.medio_url ?? ejercicio.maquina_foto_url;
                  return (
                    <li key={indice} className={estilos.ejercicio}>
                      <div className={estilos.miniatura}>
                        {imagen ? (
                          <Medio
                            url={imagen}
                            tipo={ejercicio.medio_url ? ejercicio.medio_tipo : "foto"}
                            alt={ejercicio.nombre}
                          />
                        ) : (
                          <IconoPesa tamano={26} />
                        )}
                      </div>
                      <div className={estilos.texto}>
                        <h3>
                          <span className={estilos.numero}>{indice + 1}.</span> {ejercicio.nombre}
                        </h3>
                        {ejercicio.maquina && <p className={estilos.maquina}>{ejercicio.maquina}</p>}
                        <p className={estilos.series}>
                          <strong>
                            {ejercicio.series} × {ejercicio.repeticiones}
                          </strong>
                          <span>Descanso {ejercicio.descanso_segundos} s</span>
                        </p>
                      </div>
                    </li>
                  );
                })}
              </ol>
            </div>
          </>
        )}
      </section>
    </div>,
    document.body,
  );
}
