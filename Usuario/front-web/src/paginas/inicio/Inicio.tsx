import { useCallback, useEffect, useRef, useState, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { TarjetaClinica } from "@/componentes/clinicas/TarjetaClinica";
import { CargaResultados } from "@/componentes/resultados/CargaResultados";
import { AvisoCambio } from "@/componentes/clinicas/AvisoCambio";
import { ProgresoChequeo } from "@/componentes/clinicas/ProgresoChequeo";
import { Alerta } from "@/componentes/ui/Alerta";
import { Ayuda } from "@/componentes/ui/Ayuda";
import { Boton } from "@/componentes/ui/Boton";
import { Carrusel } from "@/componentes/ui/Carrusel";
import { Celebracion } from "@/componentes/ui/Celebracion";
import { IconoDocumento } from "@/componentes/ui/Iconos";
import { useRefresco } from "@/hooks/useRefresco";
import { useSesion } from "@/hooks/useSesion";
import { useUbicacion } from "@/hooks/useUbicacion";
import { RUTAS } from "@/rutas/rutas";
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
  const { posicion, posicionParaConsultar } = useUbicacion();
  // La última posición (cada 10 m) para saber si ya llegó a la clínica, sin volver a consultar por cada paso
  const posicionActual = useRef(posicion);
  useEffect(() => {
    posicionActual.current = posicion;
  }, [posicion]);
  const [datos, setDatos] = useState<ClinicasCercanas | null>(null);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [atencion, setAtencion] = useState<Atencion | null>(null);
  const [pidiendo, setPidiendo] = useState<string | null>(null);
  const [cancelando, setCancelando] = useState(false);
  const [errorAccion, setErrorAccion] = useState<string | null>(null);
  const [celebrar, setCelebrar] = useState<string | null>(null);
  const terminarCelebracion = useCallback(() => setCelebrar(null), []);
  // Ya tiene atención en otra clínica: antes de pedirla aquí se confirma el cambio
  const [cambio, setCambio] = useState<{ desde: string; hacia: ClinicaResumen } | null>(null);
  const cerrarCambio = useCallback(() => setCambio(null), []);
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
      .atencionActual(posicionActual.current, { signal: controlador.signal })
      .then(setAtencion)
      .catch(() => undefined);
    return () => controlador.abort();
  }, [refrescoAtencion, refrescoLista, latitud, longitud]);

  useEffect(() => {
    if (refrescoAtencion > 0 || refrescoLista > 0) void actualizarSocio();
  }, [refrescoAtencion, refrescoLista, actualizarSocio]);

  // Al entrar (o volver) a esta pantalla: la clínica pudo registrar la atención mientras el socio estaba en otra
  useEffect(() => {
    void actualizarSocio();
  }, [actualizarSocio]);

  function quererAtencion(clinica: ClinicaResumen) {
    const actual = atencion?.estado === "pendiente" ? atencion : null;
    if (actual && actual.clinica.identificador !== clinica.identificador) {
      setCambio({ desde: actual.clinica.nombre, hacia: clinica });
      return;
    }
    void pedirAtencion(clinica);
  }

  // Pedirla en otra clínica reemplaza la que tenía pendiente (lo hace el back)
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
  // Paso del chequeo: 0 pedir, 1 llegar a la recepción, 2 escanear el QR (ya está en la clínica, lo dice el back),
  // 3 subir resultados, 4 todo listo
  const pendientes = socio?.pendientes ?? [];
  const pasoChequeo = atencionPendiente
    ? atencionPendiente.en_la_clinica
      ? 2
      : 1
    : pendientes.includes("atencion")
      ? 0
      : pendientes.includes("resultados")
        ? 3
        : 4;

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
        <ProgresoChequeo actual={pasoChequeo} />
      </header>

      {celebrar && (
        <Celebracion titulo="¡Atención solicitada!" detalle={celebrar} onTerminar={terminarCelebracion} />
      )}

      {cambio && (
        <AvisoCambio
          desde={cambio.desde}
          hacia={cambio.hacia.nombre}
          onCerrar={cerrarCambio}
          onConfirmar={() => {
            const nueva = cambio.hacia;
            setCambio(null);
            void pedirAtencion(nueva);
          }}
        />
      )}

      {errorAccion && (
        <Alerta>
          <span>{errorAccion}</span>
        </Alerta>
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
        <Carrusel etiqueta="Clínicas afiliadas">
          {datos.clinicas.map((clinica, indice) => (
            <div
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
                cancelando={cancelando}
                ocupado={pidiendo !== null}
                onPedirAtencion={() => quererAtencion(clinica)}
                onCancelarAtencion={() => void cancelarAtencion()}
              />
            </div>
          ))}
        </Carrusel>
      )}

      <CargaResultados
        titulo={
          <>
            Subir resultados
            <Ayuda etiqueta="Qué es Subir resultados">
              Aquí subes, en PDF, los resultados del chequeo que te realizó la clínica afiliada.
            </Ayuda>
          </>
        }
        descripcion={
          debeAtenderse
            ? "Se habilita cuando la clínica registre tu atención."
            : "Ya puedes subir los resultados que te entregó la clínica."
        }
        bloqueado={debeAtenderse}
        onSubido={() => void actualizarSocio()}
      >
        {!debeAtenderse && (
          <Link className={estilos.verResultados} to={RUTAS.resultados}>
            <IconoDocumento tamano={16} />
            Ver mis resultados
          </Link>
        )}
      </CargaResultados>
    </div>
  );
}
