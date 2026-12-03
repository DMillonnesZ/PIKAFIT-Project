import { useState } from "react";
import { IconoIa, IconoSubir, IconoTacho } from "@/componentes/ui/Iconos";
import { FORMATOS_MEDIO } from "@/constantes/rutinas";
import type { Medio, PedidoVideo, PersonaVideo } from "@/tipos/rutinas";
import estilos from "./DetalleRutina.module.css";

interface Props {
  /** Para los lectores de pantalla: "la portada" o el nombre del ejercicio. */
  nombre: string;
  medio: Medio | null;
  generando: boolean;
  errorGeneracion: string;
  /** Mensaje de la última acción que falló aquí. */
  error?: string;
  /** La máquina tiene foto: el video puede partir de ella. */
  conFoto: boolean;
  /** Quién sale por defecto (se alternan entre ejercicios). */
  personaInicial: PersonaVideo;
  generacionIa: boolean;
  maximoMb: number;
  /** Esta acción está en curso. */
  cargando: boolean;
  /** Otra acción del detalle está en curso. */
  bloqueado: boolean;
  onSubir: (archivo: File) => void;
  onQuitar: () => void;
  onGenerar: (pedido: PedidoVideo) => Promise<boolean>;
}

/** Subir, quitar o pedir a la IA la foto, GIF o video de la portada de la rutina o de un ejercicio. */
export function ControlMedio({
  nombre,
  medio,
  generando,
  errorGeneracion,
  error,
  conFoto,
  personaInicial,
  generacionIa,
  maximoMb,
  cargando,
  bloqueado,
  onSubir,
  onQuitar,
  onGenerar,
}: Props) {
  const [pidiendo, setPidiendo] = useState(false);
  const [persona, setPersona] = useState<PersonaVideo>(personaInicial);
  const [usarFoto, setUsarFoto] = useState(true);
  const [indicaciones, setIndicaciones] = useState("");
  const inactivo = bloqueado || cargando;

  async function generar() {
    if (await onGenerar({ persona, indicaciones: indicaciones.trim(), usar_foto: usarFoto })) {
      setPidiendo(false);
      setIndicaciones("");
    }
  }

  return (
    <>
      {generando && <p className={estilos.estado}>Generando el video con IA…</p>}
      {errorGeneracion && !generando && <p className={estilos.fallo}>{errorGeneracion}</p>}
      {error && <p className={estilos.fallo}>{error}</p>}

      {!generando && (
        <div className={estilos.acciones}>
          <label className={`${estilos.accion} ${inactivo ? estilos.inactiva : ""}`}>
            <IconoSubir tamano={14} />
            {cargando ? "Subiendo…" : medio ? "Cambiar" : "Subir foto, GIF o video"}
            <input
              type="file"
              accept={FORMATOS_MEDIO}
              className="solo-lectores"
              disabled={inactivo}
              title={`Hasta ${maximoMb} MB`}
              onChange={(evento) => {
                const archivo = evento.target.files?.[0];
                evento.target.value = "";
                if (archivo) onSubir(archivo);
              }}
            />
          </label>
          {generacionIa && (
            <button
              type="button"
              className={`${estilos.accion} ${pidiendo ? estilos.accionActiva : ""}`}
              disabled={inactivo}
              aria-expanded={pidiendo}
              onClick={() => setPidiendo(!pidiendo)}
            >
              <IconoIa tamano={14} />
              Generar con IA
            </button>
          )}
          {medio && (
            <button
              type="button"
              className={`${estilos.accion} ${estilos.peligro}`}
              disabled={inactivo}
              aria-label={`Quitar la foto, GIF o video de ${nombre}`}
              onClick={onQuitar}
            >
              <IconoTacho tamano={14} />
            </button>
          )}
        </div>
      )}

      {pidiendo && !generando && (
        <div className={estilos.pedido}>
          <div className={estilos.personas} role="group" aria-label="Quién hace el ejercicio">
            {(["mujer", "hombre"] as const).map((opcion) => (
              <button
                key={opcion}
                type="button"
                className={`${estilos.persona} ${persona === opcion ? estilos.personaElegida : ""}`}
                aria-pressed={persona === opcion}
                onClick={() => setPersona(opcion)}
              >
                {opcion === "mujer" ? "Mujer" : "Hombre"}
              </button>
            ))}
          </div>
          {conFoto && (
            <label className={estilos.usarFoto}>
              <input
                type="checkbox"
                checked={usarFoto}
                onChange={(evento) => setUsarFoto(evento.target.checked)}
              />
              Partir de la foto de la máquina
            </label>
          )}
          <input
            className={estilos.indicaciones}
            value={indicaciones}
            maxLength={200}
            placeholder="Cómo se hace (opcional): espalda recta, baja hasta 90°…"
            aria-label="Indicaciones para el video"
            onChange={(evento) => setIndicaciones(evento.target.value)}
          />
          <button
            type="button"
            className={`${estilos.accion} ${estilos.accionPrincipal}`}
            disabled={cargando}
            onClick={() => void generar()}
          >
            <IconoIa tamano={14} />
            {cargando ? "Pidiendo…" : "Generar"}
          </button>
        </div>
      )}
    </>
  );
}
