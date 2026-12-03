import type { CSSProperties } from "react";
import { IconoIa, IconoUsuarios } from "@/componentes/ui/Iconos";
import type { Clasificacion, Rutina } from "@/tipos/rutinas";
import { MedioEjercicio } from "./MedioEjercicio";
import estilos from "./PanelClasificacion.module.css";

interface Props {
  clasificacion: Clasificacion | null;
  /** No se pudo cargar: el catálogo sigue funcionando. */
  conError: boolean;
  onVerClasificacion: () => void;
  onAbrirRutina: (rutina: Rutina) => void;
}

/**
 * Columna "Clasificación con IA": un perfil de ejemplo con sus indicadores (los calcula el back) y las rutinas que
 * mejor le quedan. Los resultados médicos reales de cada socio solo los usa su asistente en la app.
 */
export function PanelClasificacion({
  clasificacion,
  conError,
  onVerClasificacion,
  onAbrirRutina,
}: Props) {
  const perfil = clasificacion?.perfil;
  return (
    <aside
      className={`${estilos.panel} anim-entrar-arriba`}
      style={{ "--retraso": "200ms" } as CSSProperties}
    >
      <header className={estilos.cabecera}>
        <div>
          <h2 className={estilos.titulo}>Clasificación con IA</h2>
          <p className={estilos.descripcion}>
            Recomienda rutinas según los resultados médicos y el objetivo de cada socio.
          </p>
        </div>
        <span className={estilos.iconoIa}>
          <IconoIa tamano={22} />
        </span>
      </header>

      {conError ? (
        <p className={estilos.aviso}>No se pudo cargar la clasificación.</p>
      ) : !perfil ? (
        <p className={estilos.aviso}>Cargando la clasificación…</p>
      ) : (
        <>
          <div className={estilos.perfil}>
            <p className={estilos.subtitulo}>Perfil de ejemplo</p>
            <div className={estilos.persona}>
              <span className={estilos.avatar}>
                <IconoUsuarios tamano={26} />
              </span>
              <div>
                <p className={estilos.nivel}>{perfil.nivel_sugerido}</p>
                <p className={estilos.detalle}>
                  Nivel sugerido ·{" "}
                  {perfil.molestias ? "con molestias articulares" : "sin molestias"}
                </p>
              </div>
            </div>
          </div>

          <ul className={estilos.indicadores}>
            {perfil.indicadores.map((indicador) => (
              <li key={indicador.clave} className={estilos.indicador}>
                <div className={estilos.filaIndicador}>
                  <span className={estilos.nombreIndicador}>{indicador.titulo}</span>
                  <span className={estilos.valor}>{indicador.valor}</span>
                </div>
                <div className={estilos.filaIndicador}>
                  <span className={estilos.barra}>
                    <span
                      className={`${estilos.relleno} ${indicador.tono === "bien" ? estilos.bien : ""}`}
                      style={{ width: `${indicador.barra}%` }}
                    />
                  </span>
                  <span className={estilos.detalle}>{indicador.detalle}</span>
                </div>
              </li>
            ))}
          </ul>

          <h3 className={estilos.subtitulo}>Rutinas recomendadas</h3>
          {clasificacion.recomendadas.length === 0 ? (
            <p className={estilos.aviso}>
              Cuando haya rutinas en el catálogo, aquí verás las que mejor le quedan.
            </p>
          ) : (
            <ul className={estilos.recomendadas}>
              {clasificacion.recomendadas.map(({ rutina, coincidencia }) => (
                <li key={rutina.identificador}>
                  <button
                    type="button"
                    className={estilos.recomendada}
                    onClick={() => onAbrirRutina(rutina)}
                  >
                    <span className={estilos.miniatura}>
                      <MedioEjercicio
                        medio={rutina.portada}
                        nombre={rutina.nombre}
                        tamanoIcono={20}
                      />
                    </span>
                    <span className={estilos.textoRecomendada}>
                      <span className={estilos.nombreRutina}>{rutina.nombre}</span>
                      <span className={estilos.detalle}>
                        {rutina.sede?.nombre ?? "Sin sede"} · {rutina.duracion_minutos} min
                      </span>
                    </span>
                    <span className={estilos.coincidencia}>
                      <strong>{coincidencia}%</strong>
                      <span>coincide</span>
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </>
      )}

      <button type="button" className={estilos.verClasificacion} onClick={onVerClasificacion}>
        <IconoIa tamano={18} />
        Ver clasificación IA
      </button>
    </aside>
  );
}
