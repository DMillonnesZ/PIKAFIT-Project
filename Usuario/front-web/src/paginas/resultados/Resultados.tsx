import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { CargaResultados } from "@/componentes/resultados/CargaResultados";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoDocumento, IconoFlechaAtras } from "@/componentes/ui/Iconos";
import { useSesion } from "@/hooks/useSesion";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { resultadosServicio } from "@/servicios/resultadosServicio";
import type { ArchivoResultado, MisResultados } from "@/tipos/resultados";
import { formatearFecha } from "@/utils/tiempo";
import estilos from "./Resultados.module.css";

const ESTADOS = { pendiente: "Pendiente", vigente: "Vigentes", vencido: "Vencidos" } as const;

/** "Mis resultados": el socio sube en PDF los resultados del chequeo y ve, abre o elimina los que ya subió. */
export function Resultados() {
  const { socio, actualizarSocio } = useSesion();
  const [datos, setDatos] = useState<MisResultados | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);
  const [porEliminar, setPorEliminar] = useState<string | null>(null);
  const [eliminando, setEliminando] = useState<string | null>(null);
  const [intento, setIntento] = useState(0);

  const debeAtenderse = socio?.pendientes.includes("atencion") ?? false;
  const lleno = datos ? datos.archivos.length >= datos.maximo_archivos : false;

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

  async function ver(archivo: ArchivoResultado) {
    // La pestaña se abre ya (en el clic) para que el navegador no la bloquee; el PDF llega después
    const pestana = window.open("", "_blank");
    try {
      const pdf = await resultadosServicio.archivo(archivo.codigo);
      const url = URL.createObjectURL(pdf);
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

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <Link to={RUTAS.inicio} className={estilos.volver} aria-label="Volver a las clínicas" title="Volver">
        <IconoFlechaAtras tamano={20} />
      </Link>

      <header>
        <p className={estilos.antetitulo}>Chequeo general</p>
        <h1 className={estilos.titulo}>Mis resultados</h1>
        {datos && (
          <p className={estilos.estado}>
            <span className={`${estilos.insignia} ${estilos[datos.estado]}`}>{ESTADOS[datos.estado]}</span>
            {datos.mensaje}
          </p>
        )}
      </header>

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

      <CargaResultados
        titulo="Sube tus resultados"
        descripcion={
          debeAtenderse
            ? "Se habilita cuando la clínica registre tu atención."
            : lleno && datos
              ? `Ya tienes ${datos.maximo_archivos} archivos. Elimina alguno para subir otros.`
              : "Arrastra aquí los PDF que te entregó la clínica."
        }
        bloqueado={debeAtenderse || lleno || !datos}
        limite={datos ? `Solo PDF de hasta ${datos.tamano_maximo_mb} MB cada uno.` : undefined}
        onSubido={(nuevos) => {
          setDatos(nuevos);
          void actualizarSocio();
        }}
      />

      {datos && datos.archivos.length > 0 && (
        <section className={estilos.archivos}>
          <h2>Archivos subidos</h2>
          <ul>
            {datos.archivos.map((archivo) => (
              <li key={archivo.codigo}>
                <span className={estilos.archivoIcono} aria-hidden="true">
                  <IconoDocumento />
                </span>
                <span className={estilos.archivoDatos}>
                  <strong>{archivo.nombre}</strong>
                  <small>
                    {archivo.tamano_texto} · {formatearFecha(archivo.subido_en)}
                  </small>
                </span>
                <span className={estilos.archivoAcciones}>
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
                      <button type="button" onClick={() => void ver(archivo)}>
                        Ver
                      </button>
                      <button type="button" onClick={() => setPorEliminar(archivo.codigo)}>
                        Eliminar
                      </button>
                    </>
                  )}
                </span>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  );
}
