import { useCallback, useEffect, useState, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { TarjetaClinica } from "@/componentes/clinicas/TarjetaClinica";
import { UbicacionEnVivo } from "@/componentes/clinicas/UbicacionEnVivo";
import { Alerta } from "@/componentes/ui/Alerta";
import { Ayuda } from "@/componentes/ui/Ayuda";
import { Boton } from "@/componentes/ui/Boton";
import { Celebracion } from "@/componentes/ui/Celebracion";
import { IconoDocumento, IconoSubir } from "@/componentes/ui/Iconos";
import { useRefresco } from "@/hooks/useRefresco";
import { useSesion } from "@/hooks/useSesion";
import { useUbicacion } from "@/hooks/useUbicacion";
import { rutaClinica, RUTAS } from "@/rutas/rutas";
import { clinicasServicio } from "@/servicios/clinicasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Atencion, ClinicaResumen, ClinicasCercanas } from "@/tipos/clinicas";
import estilos from "./Inicio.module.css";

/** Cada cuánto se revisa si la clínica ya registró la atención pedida (el socio escanea el QR en la app). */
const REVISAR_ATENCION_MS = 5_000;
/** Cada cuánto se actualiza la lista (abierto/cerrado cambia con la hora). */
const REVISAR_LISTA_MS = 60_000;


/**
 * Pantalla después de iniciar sesión: las clínicas afiliadas de la más cercana a la más lejana (con la ubicación en
 * tiempo real) y, al final, "Subir resultados", que se habilita cuando la clínica registra la atención.
 */
export function Inicio() {
  const { socio, actualizarSocio } = useSesion();
  const { posicionParaConsultar } = useUbicacion();
  const [datos, setDatos] = useState<ClinicasCercanas | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [atencion, setAtencion] = useState<Atencion | null>(null);
  const [pidiendo, setPidiendo] = useState<string | null>(null);
  const [cancelando, setCancelando] = useState(false);
  const [errorAccion, setErrorAccion] = useState<string | null>(null);
  const [celebrar, setCelebrar] = useState<string | null>(null);
  const terminarCelebracion = useCallback(() => setCelebrar(null), []);
  const [intento, setIntento] = useState(0);

  const refrescoLista = useRefresco(REVISAR_LISTA_MS);
  const refrescoAtencion = useRefresco(atencion?.estado === "pendiente" ? REVISAR_ATENCION_MS : null);
  const latitud = posicionParaConsultar?.latitud;
  const longitud = posicionParaConsultar?.longitud;

  // Clínicas: al entrar, al moverse más de 100 m, al volver a la pestaña y cada minuto
  useEffect(() => {
    const controlador = new AbortController();
    const punto = latitud !== undefined && longitud !== undefined ? { latitud, longitud } : null;
    clinicasServicio
      .cercanas(punto, { signal: controlador.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setError(null);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setError(ErrorApi.desde(e));
      });
    return () => controlador.abort();
  }, [latitud, longitud, refrescoLista, intento]);

  // Atención pedida y pendientes del socio: así "Subir resultados" se habilita solo, sin recargar
  useEffect(() => {
    const controlador = new AbortController();
    clinicasServicio
      .atencionActual({ signal: controlador.signal })
      .then(setAtencion)
      .catch(() => undefined);
    return () => controlador.abort();
  }, [refrescoAtencion, refrescoLista]);

  useEffect(() => {
    if (refrescoAtencion > 0 || refrescoLista > 0) void actualizarSocio();
  }, [refrescoAtencion, refrescoLista, actualizarSocio]);

  async function pedirAtencion(clinica: ClinicaResumen) {
    setPidiendo(clinica.identificador);
    setErrorAccion(null);
    try {
      const nueva = await clinicasServicio.pedirAtencion(clinica.identificador);
      setAtencion(nueva);
      setCelebrar(nueva.clinica.nombre);
    } catch (e) {
      setErrorAccion(ErrorApi.desde(e).message);
    } finally {
      setPidiendo(null);
    }
  }

  async function cancelarAtencion() {
    setCancelando(true);
    setErrorAccion(null);
    try {
      await clinicasServicio.cancelarAtencion();
      setAtencion(null);
    } catch (e) {
      setErrorAccion(ErrorApi.desde(e).message);
    } finally {
      setCancelando(false);
    }
  }

  const debeAtenderse = socio?.pendientes.includes("atencion") ?? false;
  const atencionPendiente = atencion?.estado === "pendiente" ? atencion : null;

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <header className={estilos.cabecera}>
        <div>
          <p className={estilos.antetitulo}>Chequeo general</p>
          <h1 className={estilos.titulo}>Clínicas afiliadas</h1>
          <p className={estilos.descripcion}>
            {datos?.mensaje ?? "Elige una clínica, pide tu atención y acércate con tu DNI."}
          </p>
        </div>
        <UbicacionEnVivo />
      </header>

      {celebrar && (
        <Celebracion titulo="¡Atención solicitada!" detalle={celebrar} onTerminar={terminarCelebracion} />
      )}

      {errorAccion && (
        <Alerta>
          <span>{errorAccion}</span>
        </Alerta>
      )}

      {atencionPendiente && (
        <section className={estilos.atencion} aria-live="polite">
          <div>
            <h2>Atención pedida en {atencionPendiente.clinica.nombre}</h2>
            <p>{atencionPendiente.mensaje}</p>
          </div>
          <div className={estilos.atencionAcciones}>
            {atencionPendiente.clinica.identificador && (
              <Link className={estilos.enlaceAccion} to={rutaClinica(atencionPendiente.clinica.identificador)}>
                Cómo llegar
              </Link>
            )}
            <Boton variante="discreto" onClick={cancelarAtencion} cargando={cancelando}>
              Cancelar atención
            </Boton>
          </div>
        </section>
      )}

      {error && !datos && (
        <div className={estilos.problema}>
          <Alerta>
            <span>{error.message}</span>
          </Alerta>
          <Boton tamano="compacto" onClick={() => setIntento((n) => n + 1)}>
            Reintentar
          </Boton>
        </div>
      )}

      {!datos && !error && (
        <div className={estilos.lista} aria-busy="true" aria-label="Cargando clínicas">
          {[0, 1, 2].map((n) => (
            <div key={n} className={estilos.esqueleto} />
          ))}
        </div>
      )}

      {datos && datos.clinicas.length > 0 && (
        <ul className={estilos.lista}>
          {datos.clinicas.map((clinica, indice) => (
            <li
              key={clinica.identificador}
              className="anim-entrar-arriba"
              style={{ "--retraso": `${indice * 60}ms` } as CSSProperties}
            >
              <TarjetaClinica
                clinica={clinica}
                origen={datos.origen}
                masCercana={indice === 0 && datos.origen !== "sin_ubicacion"}
                atencionAqui={atencionPendiente?.clinica.identificador === clinica.identificador}
                pidiendo={pidiendo === clinica.identificador}
                ocupado={pidiendo !== null}
                onPedirAtencion={() => void pedirAtencion(clinica)}
              />
            </li>
          ))}
        </ul>
      )}

      <section className={`${estilos.subir} ${debeAtenderse ? estilos.bloqueado : ""}`}>
        <span className={estilos.subirIcono} aria-hidden="true">
          <IconoDocumento tamano={26} />
        </span>
        <div className={estilos.subirTexto}>
          <h2>
            Subir resultados
            <Ayuda etiqueta="Qué es Subir resultados">
              Aquí subes, en PDF, los resultados del chequeo que te realizó la clínica afiliada.
            </Ayuda>
          </h2>
          <p>
            {debeAtenderse
              ? "Se habilita cuando la clínica registre tu atención."
              : "Ya puedes subir los resultados que te entregó la clínica."}
          </p>
        </div>
        {debeAtenderse ? (
          <button type="button" className={estilos.subirBoton} disabled>
            <IconoSubir />
            Subir resultados
          </button>
        ) : (
          <Link className={estilos.subirBoton} to={RUTAS.resultados}>
            <IconoSubir />
            Subir resultados
          </Link>
        )}
      </section>
    </div>
  );
}
