import { useEffect, useRef, useState, type DragEvent, type ReactNode } from "react";
import { IconoCheck, IconoNube } from "@/componentes/ui/Iconos";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { resultadosServicio } from "@/servicios/resultadosServicio";
import type { MisResultados } from "@/tipos/resultados";
import estilos from "./CargaResultados.module.css";

type Estado =
  | { tipo: "esperando" }
  | { tipo: "subiendo"; porcentaje: number; cantidad: number }
  | { tipo: "listo"; cantidad: number }
  | { tipo: "error"; mensajes: string[] };

interface Props {
  titulo: ReactNode;
  /** Debajo del título: qué hacer, o por qué aún no se puede. */
  descripcion: string;
  /** Aún no puede subir (la clínica no registró su atención o ya tiene el máximo de archivos). */
  bloqueado: boolean;
  /** "Solo PDF de hasta 10 MB cada uno." */
  limite?: string;
  onSubido: (datos: MisResultados) => void;
  /** Acciones debajo de la zona (por ejemplo, "Ver mis resultados"). */
  children?: ReactNode;
}

/** Cuánto se ve el "¡Listo!" antes de volver a dejar subir otros. */
const MOSTRAR_LISTO_MS = 2_500;

/**
 * Subir resultados en PDF: se arrastran o se eligen, y una barra muestra el avance real de la subida. Si el back
 * rechaza alguno, no se guarda ninguno y se muestra su motivo.
 */
export function CargaResultados({ titulo, descripcion, bloqueado, limite, onSubido, children }: Props) {
  const [estado, setEstado] = useState<Estado>({ tipo: "esperando" });
  const [arrastrando, setArrastrando] = useState(false);
  const selector = useRef<HTMLInputElement>(null);
  const envio = useRef<AbortController | null>(null);
  const reinicio = useRef<number | undefined>(undefined);
  const subiendo = estado.tipo === "subiendo";
  const cerrada = bloqueado || subiendo;

  // Al salir de la pantalla se corta la subida en curso
  useEffect(
    () => () => {
      envio.current?.abort();
      window.clearTimeout(reinicio.current);
    },
    [],
  );

  async function subir(lista: FileList | null) {
    const archivos = lista ? Array.from(lista) : [];
    if (archivos.length === 0 || cerrada) return;
    window.clearTimeout(reinicio.current);
    const cantidad = archivos.length;
    setEstado({ tipo: "subiendo", porcentaje: 0, cantidad });
    const controlador = new AbortController();
    envio.current = controlador;
    try {
      const datos = await resultadosServicio.subir(archivos, {
        signal: controlador.signal,
        onProgreso: (fraccion) =>
          setEstado({ tipo: "subiendo", porcentaje: Math.min(99, Math.round(fraccion * 100)), cantidad }),
      });
      setEstado({ tipo: "listo", cantidad });
      reinicio.current = window.setTimeout(() => setEstado({ tipo: "esperando" }), MOSTRAR_LISTO_MS);
      onSubido(datos);
    } catch (e) {
      if (esCancelacion(e)) {
        setEstado({ tipo: "esperando" });
        return;
      }
      const fallo = ErrorApi.desde(e);
      const mensajes = fallo.errores.archivos ?? [];
      setEstado({ tipo: "error", mensajes: mensajes.length > 0 ? mensajes : [fallo.message] });
    } finally {
      envio.current = null;
      if (selector.current) selector.current.value = "";
    }
  }

  function alSoltar(evento: DragEvent<HTMLLabelElement>) {
    evento.preventDefault();
    setArrastrando(false);
    void subir(evento.dataTransfer.files);
  }

  const clases = [
    estilos.carga,
    bloqueado ? estilos.bloqueada : "",
    arrastrando || subiendo ? estilos.activa : "",
    estado.tipo === "listo" ? estilos.lista : "",
  ];

  return (
    <section className={clases.filter(Boolean).join(" ")} aria-labelledby="titulo-carga-resultados">
      <span className={estilos.nube} aria-hidden="true">
        {estado.tipo === "listo" ? <IconoCheck tamano={40} /> : <IconoNube tamano={48} />}
      </span>
      <h2 id="titulo-carga-resultados" className={estilos.titulo}>
        {titulo}
      </h2>
      <p className={estilos.descripcion}>{descripcion}</p>

      <label
        className={`${estilos.zona} ${arrastrando ? estilos.encima : ""}`}
        onDragOver={(evento) => {
          evento.preventDefault();
          if (!cerrada) setArrastrando(true);
        }}
        onDragLeave={() => setArrastrando(false)}
        onDrop={alSoltar}
      >
        <input
          ref={selector}
          type="file"
          accept="application/pdf,.pdf"
          multiple
          className="solo-lectores"
          disabled={cerrada}
          aria-label="Elegir PDF"
          onChange={(evento) => void subir(evento.target.files)}
        />

        {estado.tipo === "subiendo" || estado.tipo === "listo" ? (
          <>
            <span
              className={estilos.barra}
              role="progressbar"
              aria-label="Avance de la subida"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={estado.tipo === "listo" ? 100 : estado.porcentaje}
            >
              <span
                className={estilos.relleno}
                style={{ width: `${estado.tipo === "listo" ? 100 : estado.porcentaje}%` }}
              />
            </span>
            {estado.tipo === "subiendo" ? (
              <>
                <strong className={estilos.estado}>
                  Subiendo… <span className={estilos.porcentaje}>{estado.porcentaje}%</span>
                </strong>
                <small>
                  {estado.cantidad === 1
                    ? "Espera mientras se sube tu PDF."
                    : `Espera mientras se suben tus ${estado.cantidad} PDF.`}
                </small>
                <button type="button" className={estilos.cancelar} onClick={() => envio.current?.abort()}>
                  Cancelar
                </button>
              </>
            ) : (
              <>
                <strong className={estilos.estado}>
                  {estado.cantidad === 1 ? "¡Resultado subido!" : "¡Resultados subidos!"}
                </strong>
                <small>Ya puedes verlos en Mis resultados.</small>
              </>
            )}
          </>
        ) : (
          <>
            {estado.tipo === "error" && (
              <span className={estilos.errores} role="alert">
                {estado.mensajes.map((mensaje) => (
                  <span key={mensaje}>{mensaje}</span>
                ))}
              </span>
            )}
            <span className={estilos.elegir} aria-hidden="true">
              {estado.tipo === "error" ? "Elegir otro PDF" : "Elegir PDF"}
            </span>
            {limite && <small>{limite}</small>}
          </>
        )}
      </label>

      {children && <div className={estilos.acciones}>{children}</div>}
    </section>
  );
}
