import { useCallback, useEffect, useRef, useState, type CSSProperties } from "react";
import { Link } from "react-router-dom";
import { AvisoCambio } from "@/componentes/clinicas/AvisoCambio";
import { BarraClinicas, type Origen } from "@/componentes/clinicas/BarraClinicas";
import { EscanerQr } from "@/componentes/clinicas/EscanerQr";
import { ProgresoChequeo } from "@/componentes/clinicas/ProgresoChequeo";
import { TarjetaClinica } from "@/componentes/clinicas/TarjetaClinica";
import { CargaResultados } from "@/componentes/resultados/CargaResultados";
import { Alerta } from "@/componentes/ui/Alerta";
import { Ayuda } from "@/componentes/ui/Ayuda";
import { Boton } from "@/componentes/ui/Boton";
import { Carrusel } from "@/componentes/ui/Carrusel";
import { Celebracion } from "@/componentes/ui/Celebracion";
import { IconoChevron, IconoDocumento } from "@/componentes/ui/Iconos";
import { RayoPartido } from "@/componentes/ui/RayoPartido";
import { TransicionPixeles } from "@/componentes/ui/TransicionPixeles";
import { useEsperaUbicacion } from "@/hooks/useEsperaUbicacion";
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
/** Pausa al escribir en el buscador antes de consultar (no se consulta por cada letra). */
const PAUSA_BUSQUEDA_MS = 350;

/**
 * Pantalla después de iniciar sesión: las clínicas afiliadas de la más cercana a la más lejana (con la ubicación en
 * tiempo real) y, al final, "Subir resultados", que se habilita cuando la clínica registra la atención.
 */
export function Inicio() {
  const { socio, actualizarSocio } = useSesion();
  const { posicion, posicionParaConsultar } = useUbicacion();
  const esperandoUbicacion = useEsperaUbicacion();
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
  const [celebrar, setCelebrar] = useState<{ titulo: string; detalle: string } | null>(null);
  const terminarCelebracion = useCallback(() => setCelebrar(null), []);
  // Ya tiene atención en otra clínica: antes de pedirla aquí se confirma el cambio
  const [cambio, setCambio] = useState<{ desde: string; hacia: ClinicaResumen } | null>(null);
  const cerrarCambio = useCallback(() => setCambio(null), []);
  const [intento, setIntento] = useState(0);
  // Barra: lo escrito (se consulta tras una pausa), desde dónde ordenar y solo las que atienden ahora
  const [busqueda, setBusqueda] = useState("");
  const [buscar, setBuscar] = useState("");
  const [origen, setOrigen] = useState<Origen>("ubicacion");
  const [conServicio, setConServicio] = useState(false);
  const [escaneando, setEscaneando] = useState(false);
  const cerrarEscaner = useCallback(() => setEscaneando(false), []);
  // "Continuar": con el chequeo completo, la pantalla se tapa y destapa en pixeles; si no, el aviso del rayo
  const [saliendo, setSaliendo] = useState(false);
  const terminarSalida = useCallback(() => setSaliendo(false), []);
  const [sinPoderSeguir, setSinPoderSeguir] = useState(false);
  const cerrarAvisoSeguir = useCallback(() => setSinPoderSeguir(false), []);

  useEffect(() => {
    const reloj = window.setTimeout(() => setBuscar(busqueda.trim()), PAUSA_BUSQUEDA_MS);
    return () => window.clearTimeout(reloj);
  }, [busqueda]);

  const refrescoLista = useRefresco(REVISAR_LISTA_MS);
  const refrescoAtencion = useRefresco(atencion?.estado === "pendiente" ? REVISAR_ATENCION_MS : null);
  const latitud = posicionParaConsultar?.latitud;
  const longitud = posicionParaConsultar?.longitud;
  const desdeUbicacion = origen === "ubicacion";

  // Clínicas: al entrar (con la ubicación, si la comparte), al moverse más de 100 m, al volver a la pestaña, cada
  // minuto y al cambiar la búsqueda o los filtros (los aplica el back)
  useEffect(() => {
    if (esperandoUbicacion && desdeUbicacion) return;
    const controlador = new AbortController();
    const punto =
      desdeUbicacion && latitud !== undefined && longitud !== undefined ? { latitud, longitud } : null;
    clinicasServicio
      .cercanas(punto, { buscar, conServicio }, { signal: controlador.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setError(null);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setError(ErrorApi.desde(e));
      });
    return () => controlador.abort();
  }, [latitud, longitud, desdeUbicacion, esperandoUbicacion, refrescoLista, intento, buscar, conServicio]);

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
      setCelebrar({ titulo: "¡Atención solicitada!", detalle: nueva.clinica.nombre });
    } catch (e) {
      setErrorAccion(ErrorApi.desde(e).message);
    } finally {
      setPidiendo(null);
    }
  }

  // El QR de la recepción registra la atención: se celebra y "Subir resultados" se habilita sin recargar
  async function registrarQr(texto: string) {
    const registrada = await clinicasServicio.escanearQr(texto);
    setEscaneando(false);
    setAtencion(registrada);
    setCelebrar({ titulo: "¡Atención registrada!", detalle: registrada.clinica.nombre });
    void actualizarSocio();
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
            {datos && datos.clinicas.length > 0
              ? datos.mensaje
              : "Elige una clínica, pide tu atención y acércate con tu DNI."}
          </p>
        </div>
        <ProgresoChequeo actual={pasoChequeo} />
      </header>

      <BarraClinicas
        busqueda={busqueda}
        onBuscar={setBusqueda}
        origen={origen}
        onOrigen={setOrigen}
        conServicio={conServicio}
        onConServicio={setConServicio}
        puedeEscanear={atencionPendiente !== null}
        destacarQr={pasoChequeo === 2}
        onEscanear={() => setEscaneando(true)}
      />

      {escaneando && (
        <EscanerQr clinica={atencionPendiente?.clinica.nombre} onLeido={registrarQr} onCerrar={cerrarEscaner} />
      )}

      {celebrar && (
        <Celebracion titulo={celebrar.titulo} detalle={celebrar.detalle} onTerminar={terminarCelebracion} />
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

      {/* Ninguna coincide con la búsqueda o los filtros (o aún no hay clínicas): el motivo lo da el back */}
      {datos && datos.clinicas.length === 0 && (
        <div className={estilos.vacio}>
          <p>{datos.mensaje}</p>
          {(buscar || conServicio) && (
            <Boton
              tamano="compacto"
              onClick={() => {
                setBusqueda("");
                setBuscar("");
                setConServicio(false);
              }}
            >
              Ver todas las clínicas
            </Boton>
          )}
        </div>
      )}

      {/* La más cercana al centro y las demás a ambos lados; sin distancias (por nombre), de izquierda a derecha */}
      {datos && datos.clinicas.length > 0 && (
        <Carrusel etiqueta="Clínicas afiliadas" desdeElCentro={datos.origen !== "sin_ubicacion"}>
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

      {/* Sin el chequeo completo, avisa qué le falta; a dónde lleva se conecta en la Fase 2 */}
      <div className={estilos.continuar}>
        <Boton
          tamano="compacto"
          deshabilitado={saliendo}
          onClick={() => (pasoChequeo < 4 ? setSinPoderSeguir(true) : setSaliendo(true))}
        >
          Continuar
          <IconoChevron tamano={18} />
        </Boton>
      </div>

      {saliendo && <TransicionPixeles onTerminar={terminarSalida} />}

      {sinPoderSeguir && (
        <RayoPartido
          titulo="¡Aún no puedes continuar!"
          mensaje={
            pendientes.includes("atencion")
              ? "Primero pide tu atención en una clínica afiliada y escanea el QR de su recepción."
              : "Sube en PDF los resultados que te entregó la clínica."
          }
          onCerrar={cerrarAvisoSeguir}
        />
      )}
    </div>
  );
}
