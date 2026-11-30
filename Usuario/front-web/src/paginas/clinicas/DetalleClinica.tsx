import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ComoLlegar } from "@/componentes/clinicas/ComoLlegar";
import { FotoClinica } from "@/componentes/clinicas/FotoClinica";
import { Alerta } from "@/componentes/ui/Alerta";
import {
  IconoFlechaAtras,
  IconoReloj,
  IconoRuta,
  IconoTelefono,
  IconoUbicacion,
} from "@/componentes/ui/Iconos";
import { useRefresco } from "@/hooks/useRefresco";
import { useUbicacion } from "@/hooks/useUbicacion";
import { RUTAS } from "@/rutas/rutas";
import { clinicasServicio } from "@/servicios/clinicasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { ComoLlegar as Ruta, DetalleClinica as Detalle } from "@/tipos/clinicas";
import estilos from "./DetalleClinica.module.css";

/** Si el navegador aún no responde con la ubicación, la ruta se calcula desde la sede pasado este tiempo. */
const ESPERA_UBICACION_MS = 4_000;
const REVISAR_DETALLE_MS = 60_000;

/** Detalle de la clínica: cómo llegar (mapa, modos e indicaciones), horario y guía del chequeo. */
export function DetalleClinica() {
  const { identificador = "" } = useParams();
  const { estado: estadoUbicacion, posicion, posicionParaConsultar, solicitar } = useUbicacion();
  const [detalle, setDetalle] = useState<Detalle | null>(null);
  const [errorDetalle, setErrorDetalle] = useState<ErrorApi | null>(null);
  const [ruta, setRuta] = useState<Ruta | null>(null);
  const [problemaRuta, setProblemaRuta] = useState<string | null>(null);
  const [intentoRuta, setIntentoRuta] = useState(0);
  const [esperaVencida, setEsperaVencida] = useState(false);

  const refrescoDetalle = useRefresco(REVISAR_DETALLE_MS);
  const latitud = posicionParaConsultar?.latitud;
  const longitud = posicionParaConsultar?.longitud;
  const esperandoUbicacion = (estadoUbicacion === "sin_pedir" || estadoUbicacion === "buscando") && !esperaVencida;

  // Aquí se necesita la ubicación (el mapa de Cómo llegar): si aún no dio permiso, el navegador lo pide
  useEffect(() => {
    solicitar();
  }, [solicitar]);

  useEffect(() => {
    const reloj = window.setTimeout(() => setEsperaVencida(true), ESPERA_UBICACION_MS);
    return () => window.clearTimeout(reloj);
  }, []);

  useEffect(() => {
    const controlador = new AbortController();
    const punto = latitud !== undefined && longitud !== undefined ? { latitud, longitud } : null;
    clinicasServicio
      .detalle(identificador, punto, { signal: controlador.signal })
      .then((respuesta) => {
        setDetalle(respuesta);
        setErrorDetalle(null);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setErrorDetalle(ErrorApi.desde(e));
      });
    return () => controlador.abort();
  }, [identificador, latitud, longitud, refrescoDetalle]);

  // La ruta: con la ubicación (o desde la sede si no la comparte) y de nuevo al moverse más de 100 m
  useEffect(() => {
    if (esperandoUbicacion) return;
    const controlador = new AbortController();
    const punto = latitud !== undefined && longitud !== undefined ? { latitud, longitud } : null;
    clinicasServicio
      .comoLlegar(identificador, punto, { signal: controlador.signal })
      .then((respuesta) => {
        setRuta(respuesta);
        setProblemaRuta(null);
      })
      .catch((e: unknown) => {
        if (esCancelacion(e)) return;
        setRuta(null);
        setProblemaRuta(ErrorApi.desde(e).message);
      });
    return () => controlador.abort();
  }, [identificador, latitud, longitud, esperandoUbicacion, intentoRuta]);

  if (errorDetalle && !detalle) {
    return (
      <div className={estilos.pagina}>
        <Volver />
        <Alerta>
          <span>{errorDetalle.message}</span>
        </Alerta>
      </div>
    );
  }

  if (!detalle) {
    return (
      <div className={estilos.pagina} aria-busy="true">
        <Volver />
        <div className={estilos.esqueleto} />
      </div>
    );
  }

  const direccion = [detalle.direccion, detalle.distrito, detalle.provincia].filter(Boolean).join(", ");

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      {/* La flecha y, a su lado, el nombre con su dirección: sin espacio vacío arriba */}
      <header className={estilos.cabecera}>
        <Volver />
        <div className={estilos.encabezado}>
          <h1 className={estilos.nombre}>{detalle.nombre}</h1>
          <div className={estilos.datos}>
            <p className={estilos.dato}>
              <IconoUbicacion tamano={16} />
              {direccion}
            </p>
            {detalle.distancia_texto && (
              <p className={estilos.dato}>
                <IconoRuta tamano={16} />a {detalle.distancia_texto} de tu ubicación
              </p>
            )}
          </div>
        </div>
      </header>

      <div className={estilos.columnas}>
        <ComoLlegar
          ruta={ruta}
          problema={problemaRuta}
          mapaUrl={detalle.mapa_url}
          enVivo={posicion}
          onReintentar={() => setIntentoRuta((n) => n + 1)}
        />

        <aside className={estilos.lateral}>
          <section className={`${estilos.tarjeta} ${estilos.sinRelleno}`}>
            <div className={estilos.foto}>
              <FotoClinica url={detalle.foto_url} nombre={detalle.nombre} />
            </div>
            <div className={estilos.relleno}>
              {detalle.descripcion && <p className={estilos.texto}>{detalle.descripcion}</p>}
              {detalle.telefono && (
                <a className={estilos.telefono} href={`tel:${detalle.telefono}`}>
                  <IconoTelefono />
                  {detalle.telefono}
                </a>
              )}
            </div>
          </section>

          <section className={estilos.tarjeta}>
            <h2>
              <IconoReloj />
              Horario
            </h2>
            <dl className={estilos.horario}>
              {detalle.horario.map((dia) => (
                <div key={dia.dia}>
                  <dt>{dia.nombre}</dt>
                  <dd className={dia.abierto ? undefined : estilos.cerrado}>
                    {dia.abierto ? `${dia.apertura} – ${dia.cierre}` : "Cerrado"}
                  </dd>
                </div>
              ))}
            </dl>
          </section>

          {detalle.guia.length > 0 && (
            <section className={estilos.tarjeta}>
              <h2>Antes de ir</h2>
              <ol className={estilos.guia}>
                {detalle.guia.map((paso) => (
                  <li key={paso}>{paso}</li>
                ))}
              </ol>
            </section>
          )}
        </aside>
      </div>
    </div>
  );
}

function Volver() {
  return (
    <Link to={RUTAS.inicio} className={estilos.volver} aria-label="Volver a las clínicas" title="Volver">
      <IconoFlechaAtras tamano={20} />
    </Link>
  );
}
