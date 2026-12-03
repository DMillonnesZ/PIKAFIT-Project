import { useEffect, useRef, useState, type ChangeEvent, type DragEvent } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoClip, IconoSalud } from "@/componentes/ui/Iconos";
import { LogoArchivo } from "@/componentes/ui/LogoArchivo";
import { useSesion } from "@/hooks/useSesion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { resultadosServicio } from "@/servicios/resultadosServicio";
import type { ArchivoResultado, MisResultados } from "@/tipos/resultados";
import { tipoDeArchivo } from "@/utils/tipoArchivo";
import estilos from "./Resultados.module.css";

const ESTADOS = { pendiente: "Pendiente", vigente: "Vigentes", vencido: "Vencidos" } as const;
const ETIQUETA_TIPO = { pdf: "PDF", word: "Word", excel: "Excel", imagen: "Imagen" } as const;
/** "2026-12-02" (fecha de Perú). */
const FECHA_CARGA = new Intl.DateTimeFormat("en-CA", { timeZone: "America/Lima" });

/** "Examen de sangre.pdf" → "Examen de sangre". */
function sinExtension(nombre: string): string {
  return nombre.replace(/\.[a-z0-9]{2,5}$/i, "");
}

/**
 * "Mis resultados": el socio ve los resultados del chequeo que subió (en una tabla con su tipo de archivo), los abre,
 * los elimina y sube otros.
 */
export function Resultados() {
  const { socio, actualizarSocio } = useSesion();
  const [datos, setDatos] = useState<MisResultados | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [porEliminar, setPorEliminar] = useState<string | null>(null);
  const [eliminando, setEliminando] = useState<string | null>(null);
  const [subiendo, setSubiendo] = useState<number | null>(null);
  const [arrastrando, setArrastrando] = useState(false);
  const [intento, setIntento] = useState(0);
  const selector = useRef<HTMLInputElement>(null);
  const envio = useRef<AbortController | null>(null);

  const debeAtenderse = socio?.pendientes.includes("atencion") ?? false;
  const lleno = datos ? datos.archivos.length >= datos.maximo_archivos : false;
  const puedeSubir = Boolean(datos) && !debeAtenderse && !lleno && subiendo === null;

  useEffect(() => {
    const controlador = new AbortController();
    resultadosServicio
      .ver({ signal: controlador.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setErrorCarga(null);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setErrorCarga(ErrorApi.desde(e));
      });
    return () => controlador.abort();
  }, [intento]);

  // Al salir de la pantalla se corta la subida en curso
  useEffect(() => () => envio.current?.abort(), []);

  async function subir(archivos: File[]) {
    if (archivos.length === 0 || !puedeSubir) return;
    setAviso(null);
    setSubiendo(0);
    const controlador = new AbortController();
    envio.current = controlador;
    try {
      const nuevos = await resultadosServicio.subir(archivos, {
        signal: controlador.signal,
        onProgreso: (fraccion) => setSubiendo(Math.min(99, Math.round(fraccion * 100))),
      });
      setDatos(nuevos);
      void actualizarSocio();
    } catch (e) {
      if (!esCancelacion(e)) {
        const fallo = ErrorApi.desde(e);
        setAviso(fallo.errores.archivos?.join(" ") ?? fallo.message);
      }
    } finally {
      envio.current = null;
      setSubiendo(null);
    }
  }

  function alElegir(evento: ChangeEvent<HTMLInputElement>) {
    void subir(Array.from(evento.target.files ?? []));
    evento.target.value = "";
  }

  function alSoltar(evento: DragEvent) {
    evento.preventDefault();
    setArrastrando(false);
    void subir(Array.from(evento.dataTransfer.files));
  }

  async function ver(archivo: ArchivoResultado) {
    // La pestaña se abre ya (en el clic) para que el navegador no la bloquee; el archivo llega después
    const pestana = window.open("", "_blank");
    try {
      const contenido = await resultadosServicio.archivo(archivo.codigo);
      const url = URL.createObjectURL(contenido);
      if (pestana) pestana.location.href = url;
      else window.location.assign(url);
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000);
    } catch (e) {
      pestana?.close();
      setAviso(ErrorApi.desde(e).message);
    }
  }

  async function eliminar(archivo: ArchivoResultado) {
    setEliminando(archivo.codigo);
    setAviso(null);
    try {
      setDatos(await resultadosServicio.eliminar(archivo.codigo));
      setPorEliminar(null);
      await actualizarSocio();
    } catch (e) {
      setAviso(ErrorApi.desde(e).message);
    } finally {
      setEliminando(null);
    }
  }

  // Por qué aún no puede subir (o hasta cuánto)
  const ayudaSubir = !datos
    ? ""
    : debeAtenderse
      ? "Se habilita cuando la clínica registre tu atención."
      : lleno
        ? `Ya tienes ${datos.maximo_archivos} archivos. Elimina alguno para subir otros.`
        : `PDF de hasta ${datos.tamano_maximo_mb} MB cada uno.`;

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <header className={estilos.cabecera}>
        <span className={estilos.iconoSalud} aria-hidden="true">
          <IconoSalud tamano={34} />
        </span>
        <div>
          <p className={estilos.antetitulo}>Tu acceso</p>
          <p className={estilos.migas}>
            <span>Salud</span>
            <span>Resultados</span>
          </p>
        </div>
      </header>

      <h1 className={estilos.titulo}>
        Mis <span>Resultados</span>
      </h1>

      {datos && (
        <p className={estilos.estado}>
          <span className={`${estilos.insignia} ${estilos[datos.estado]}`}>{ESTADOS[datos.estado]}</span>
          {datos.mensaje}
        </p>
      )}

      <div className={estilos.subir}>
        <input ref={selector} type="file" accept="application/pdf,.pdf" multiple hidden onChange={alElegir} />
        <button
          type="button"
          className={estilos.botonSubir}
          onClick={() => selector.current?.click()}
          disabled={!puedeSubir}
        >
          {subiendo !== null ? (
            <>
              <span className={`${estilos.girando} anim-girar`} aria-hidden="true" />
              Subiendo {subiendo}%
            </>
          ) : (
            <>
              <IconoClip tamano={18} />
              Subir nuevo archivo
            </>
          )}
        </button>
        {ayudaSubir && <small>{ayudaSubir}</small>}
      </div>

      {errorCarga && !datos && (
        <div className={estilos.problema}>
          <Alerta>
            <span>{errorCarga.message}</span>
          </Alerta>
          <Boton tamano="compacto" onClick={() => setIntento((n) => n + 1)}>
            Reintentar
          </Boton>
        </div>
      )}

      {aviso && (
        <Alerta>
          <span>{aviso}</span>
        </Alerta>
      )}

      {/* Tabla de archivos: también se pueden soltar aquí los PDF */}
      <section
        className={`${estilos.tarjeta} ${arrastrando ? estilos.soltando : ""}`}
        aria-label="Tus resultados"
        onDragOver={(evento) => {
          evento.preventDefault();
          if (puedeSubir) setArrastrando(true);
        }}
        onDragLeave={() => setArrastrando(false)}
        onDrop={alSoltar}
      >
        <table className={estilos.tabla}>
          <thead>
            <tr>
              <th scope="col">Fecha de carga</th>
              <th scope="col">Tipo de archivo</th>
              <th scope="col" className={estilos.descripcion}>
                Descripción
              </th>
              <th scope="col">
                <span className="solo-lectores">Acciones</span>
              </th>
            </tr>
          </thead>
          <tbody>
            {!datos ? (
              <tr>
                <td colSpan={4} className={estilos.vacio}>
                  {errorCarga ? "No se pudieron cargar tus resultados." : "Cargando tus resultados…"}
                </td>
              </tr>
            ) : datos.archivos.length === 0 ? (
              <tr>
                <td colSpan={4} className={estilos.vacio}>
                  Aún no subes resultados.
                </td>
              </tr>
            ) : (
              datos.archivos.map((archivo) => {
                const tipo = tipoDeArchivo(archivo.nombre);
                return (
                  <tr key={archivo.codigo} className="anim-entrar-arriba">
                    <td className={estilos.fecha}>{FECHA_CARGA.format(new Date(archivo.subido_en))}</td>
                    <td>
                      <span className={estilos.archivo}>
                        <LogoArchivo tipo={tipo} tamano={26} />
                        <span>{sinExtension(archivo.nombre)}</span>
                      </span>
                    </td>
                    <td className={estilos.descripcion}>
                      {ETIQUETA_TIPO[tipo]} · {archivo.tamano_texto}
                    </td>
                    <td className={estilos.acciones}>
                      {porEliminar === archivo.codigo ? (
                        <>
                          <button
                            type="button"
                            className={estilos.peligro}
                            onClick={() => void eliminar(archivo)}
                            disabled={eliminando !== null}
                          >
                            {eliminando === archivo.codigo ? "Eliminando…" : "Sí, eliminar"}
                          </button>
                          <button type="button" onClick={() => setPorEliminar(null)} disabled={eliminando !== null}>
                            No
                          </button>
                        </>
                      ) : (
                        <>
                          <button type="button" className={estilos.ver} onClick={() => void ver(archivo)}>
                            Ver
                          </button>
                          <button type="button" onClick={() => setPorEliminar(archivo.codigo)}>
                            Eliminar
                          </button>
                        </>
                      )}
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>

        <p className={estilos.nota}>
          Mantener tu información de salud actualizada nos ayuda a optimizar y personalizar tu rutina de entrenamiento
          de manera efectiva.
        </p>
      </section>
    </div>
  );
}
