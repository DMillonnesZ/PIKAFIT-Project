import { IconoIa, IconoSubir, IconoTacho } from "@/componentes/ui/Iconos";
import { FORMATOS_MEDIO } from "@/constantes/rutinas";
import type { Medio, PedidoVideo, PersonaVideo } from "@/tipos/rutinas";
import controles from "./DetalleRutina.module.css";
import { MedioEjercicio } from "./MedioEjercicio";
import estilos from "./SelectorMedio.module.css";

/** Archivo elegido en el formulario y su vista previa (URL local del navegador). */
export interface ArchivoElegido {
  archivo: File;
  vista: string;
}

export interface MedioElegido {
  archivo: ArchivoElegido | null;
  /** Video que se pide a la IA al guardar. */
  ia: PedidoVideo | null;
}

interface Props extends MedioElegido {
  /** Para los lectores de pantalla: "la portada" o "el ejercicio 2". */
  nombre: string;
  /** Lo que ya tiene guardado (al editar). */
  actual: Medio | null;
  /** La máquina tiene foto: el video puede partir de ella. */
  conFoto: boolean;
  generacionIa: boolean;
  maximoMb: number;
  personaInicial: PersonaVideo;
  error?: string;
  onCambiar: (medio: MedioElegido) => void;
}

const TEXTO_ACTUAL: Record<Medio["tipo"], string> = {
  foto: "Tiene foto",
  gif: "Tiene GIF",
  video: "Tiene video",
};

/**
 * Foto, GIF o video de la portada o de un ejercicio dentro del formulario: se ve la vista previa al elegirlo o se
 * marca para generarlo con IA. Se sube o se pide al guardar la rutina.
 */
export function SelectorMedio({
  nombre,
  archivo,
  ia,
  actual,
  conFoto,
  generacionIa,
  maximoMb,
  personaInicial,
  error,
  onCambiar,
}: Props) {
  function elegir(nuevo: MedioElegido) {
    if (archivo && archivo !== nuevo.archivo) URL.revokeObjectURL(archivo.vista);
    onCambiar(nuevo);
  }

  const cambiarIa = (cambios: Partial<PedidoVideo>) =>
    ia && elegir({ archivo: null, ia: { ...ia, ...cambios } });
  const esVideo = archivo?.archivo.type.startsWith("video/") ?? false;
  const estado = archivo
    ? archivo.archivo.name
    : ia
      ? "Se genera con IA al guardar"
      : actual
        ? `${TEXTO_ACTUAL[actual.tipo]}: elige otro para cambiarlo`
        : `Foto, GIF o video (opcional, hasta ${maximoMb} MB)`;

  return (
    <div className={estilos.selector}>
      <span className={estilos.vista}>
        {archivo ? (
          esVideo ? (
            <video
              className={estilos.medio}
              src={archivo.vista}
              aria-label={nombre}
              autoPlay
              loop
              muted
              playsInline
            />
          ) : (
            <img className={estilos.medio} src={archivo.vista} alt={`Vista previa de ${nombre}`} />
          )
        ) : ia ? (
          <span className={estilos.conIa} aria-hidden="true">
            <IconoIa tamano={26} />
          </span>
        ) : (
          <MedioEjercicio medio={actual} nombre={nombre} tamanoIcono={26} />
        )}
      </span>

      <div className={estilos.datos}>
        <p className={`${estilos.estado} ${ia ? estilos.estadoIa : ""}`}>{estado}</p>
        <div className={controles.acciones}>
          <label className={controles.accion}>
            <IconoSubir tamano={14} />
            {archivo || actual ? "Cambiar" : "Subir foto, GIF o video"}
            <input
              type="file"
              accept={FORMATOS_MEDIO}
              className="solo-lectores"
              title={`Hasta ${maximoMb} MB`}
              onChange={(evento) => {
                const elegido = evento.target.files?.[0];
                evento.target.value = "";
                if (elegido)
                  elegir({
                    archivo: { archivo: elegido, vista: URL.createObjectURL(elegido) },
                    ia: null,
                  });
              }}
            />
          </label>
          {generacionIa && (
            <button
              type="button"
              className={`${controles.accion} ${ia ? controles.accionActiva : ""}`}
              aria-pressed={ia !== null}
              onClick={() =>
                elegir({
                  archivo: null,
                  ia: ia ? null : { persona: personaInicial, indicaciones: "", usar_foto: true },
                })
              }
            >
              <IconoIa tamano={14} />
              Generar con IA
            </button>
          )}
          {(archivo || ia) && (
            <button
              type="button"
              className={`${controles.accion} ${controles.peligro}`}
              aria-label={`Quitar lo elegido para ${nombre}`}
              onClick={() => elegir({ archivo: null, ia: null })}
            >
              <IconoTacho tamano={14} />
            </button>
          )}
        </div>

        {ia && (
          <div className={controles.pedido}>
            <div className={controles.personas} role="group" aria-label="Quién hace el ejercicio">
              {(["mujer", "hombre"] as const).map((opcion) => (
                <button
                  key={opcion}
                  type="button"
                  className={`${controles.persona} ${ia.persona === opcion ? controles.personaElegida : ""}`}
                  aria-pressed={ia.persona === opcion}
                  onClick={() => cambiarIa({ persona: opcion })}
                >
                  {opcion === "mujer" ? "Mujer" : "Hombre"}
                </button>
              ))}
            </div>
            {conFoto && (
              <label className={controles.usarFoto}>
                <input
                  type="checkbox"
                  checked={ia.usar_foto}
                  onChange={(evento) => cambiarIa({ usar_foto: evento.target.checked })}
                />
                Partir de la foto de la máquina
              </label>
            )}
            <input
              className={controles.indicaciones}
              value={ia.indicaciones}
              maxLength={200}
              placeholder="Cómo se hace (opcional): espalda recta, baja hasta 90°…"
              aria-label={`Indicaciones para el video de ${nombre}`}
              onChange={(evento) => cambiarIa({ indicaciones: evento.target.value })}
            />
          </div>
        )}
        {error && <p className={controles.fallo}>{error}</p>}
      </div>
    </div>
  );
}
