import { useCallback, useEffect, useState, type CSSProperties } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { IconoCheck, IconoInfo, IconoReloj } from "@/componentes/ui/Iconos";
import { OBJETIVOS } from "@/constantes/objetivos";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { iaServicio } from "@/servicios/iaServicio";
import type { CatalogoRutinas, Objetivo, Recomendacion, RutinaAnalizada } from "@/tipos/ia";
import { DetalleRutina } from "./DetalleRutina";
import estilos from "./RutinaDeHoy.module.css";

function TarjetaRutina({ rutina, orden, alAbrir }: { rutina: RutinaAnalizada; orden: number; alAbrir: () => void }) {
  return (
    <li
      className={`${estilos.rutina} anim-entrar-arriba`}
      style={{ "--retraso": `${Math.min(orden, 8) * 70}ms` } as CSSProperties}
    >
      <button type="button" className={estilos.abrir} onClick={alAbrir} aria-label={`Ver la rutina ${rutina.nombre}`}>
        <div className={estilos.portada}>
          {rutina.portada_url && rutina.portada_tipo === "video" ? (
            <video src={rutina.portada_url} muted loop autoPlay playsInline aria-hidden="true" />
          ) : rutina.portada_url ? (
            <img src={rutina.portada_url} alt="" loading="lazy" />
          ) : (
            <span className={estilos.portadaVacia} aria-hidden="true">
              {rutina.nombre.charAt(0)}
            </span>
          )}
          {rutina.estado === "recomendada" && (
            <span className={estilos.sello}>
              <IconoCheck tamano={14} />
              Recomendada
            </span>
          )}
        </div>
        <div className={estilos.cuerpo}>
          <h3>{rutina.nombre}</h3>
          <p className={estilos.datos}>
            <span>{rutina.objetivo_texto}</span>
            <span>{rutina.nivel_texto}</span>
            <span>
              <IconoReloj tamano={13} /> {rutina.duracion_minutos} min
            </span>
            <span>
              {rutina.ejercicios} {rutina.ejercicios === 1 ? "ejercicio" : "ejercicios"}
            </span>
          </p>
          {rutina.motivo && <p className={estilos.motivo}>{rutina.motivo}</p>}
        </div>
      </button>
    </li>
  );
}

/**
 * Rutina de hoy: la IA lee los resultados médicos del socio y le recomienda rutinas del catálogo del gimnasio (el que
 * arma el panel), cada una con su motivo. Las que podrían afectar su salud el back ya no las envía: no se muestran. El
 * análisis lo hace y lo guarda el back.
 */
export function RutinaDeHoy() {
  const [datos, setDatos] = useState<Recomendacion | null>(null);
  const [objetivo, setObjetivo] = useState<Objetivo | null>(null);
  const [analizando, setAnalizando] = useState(false);
  const [error, setError] = useState("");
  const [catalogo, setCatalogo] = useState<CatalogoRutinas | null>(null);
  const [filtro, setFiltro] = useState<Objetivo | null>(null);
  const [abierta, setAbierta] = useState<string | null>(null);
  const cerrarDetalle = useCallback(() => setAbierta(null), []);

  useEffect(() => {
    const controlador = new AbortController();
    const fallo = (causa: unknown) => {
      if (!esCancelacion(causa)) setError(ErrorApi.desde(causa).message);
    };
    iaServicio
      .recomendacion({ signal: controlador.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setObjetivo(respuesta.objetivo ?? null);
      })
      .catch(fallo);
    iaServicio.catalogo({ signal: controlador.signal }).then(setCatalogo).catch(fallo);
    return () => controlador.abort();
  }, []);

  async function analizar() {
    setAnalizando(true);
    setError("");
    try {
      setDatos(await iaServicio.analizar(objetivo));
      // El catálogo se vuelve a marcar con el análisis nuevo
      setCatalogo(await iaServicio.catalogo());
    } catch (causa) {
      setError(ErrorApi.desde(causa).message);
    } finally {
      setAnalizando(false);
    }
  }

  const analizado = datos?.resumen !== undefined;
  const objetivosDelCatalogo = OBJETIVOS.filter((opcion) =>
    catalogo?.rutinas.some((rutina) => rutina.objetivo === opcion.valor),
  );
  const delCatalogo = (catalogo?.rutinas ?? [])
    .filter((rutina) => !filtro || rutina.objetivo === filtro)
    // Primero las que le recomienda la IA
    .sort((una, otra) => Number(otra.estado === "recomendada") - Number(una.estado === "recomendada"));

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <header>
        <p className={estilos.antetitulo}>Tu entrenamiento</p>
        <h1 className={estilos.titulo}>Rutina de hoy</h1>
        <p className={estilos.descripcion}>
          La IA lee los resultados de tu chequeo y elige las rutinas del gimnasio que te convienen. Las que podrían
          afectar tu salud no aparecen.
        </p>
      </header>

      {error && <Alerta>{error}</Alerta>}

      {!datos && !error && <p className={estilos.cargando}>Cargando tu análisis…</p>}

      {datos && !datos.disponible && (
        <Alerta tipo="aviso">El análisis con IA no está disponible por ahora. Vuelve a intentarlo más tarde.</Alerta>
      )}

      {/* Los resultados se suben al elegir la clínica (es obligatorio): aquí ya están */}
      {datos && datos.disponible && datos.con_resultados && (
        <section className={estilos.pedido} aria-labelledby="rutina-objetivo">
          <h2 id="rutina-objetivo">¿Qué buscas?</h2>
          <div className={estilos.objetivos} role="group" aria-label="Tu objetivo">
            {OBJETIVOS.map((opcion) => (
              <button
                key={opcion.valor}
                type="button"
                className={`${estilos.objetivo} ${objetivo === opcion.valor ? estilos.objetivoElegido : ""}`}
                aria-pressed={objetivo === opcion.valor}
                onClick={() => setObjetivo(objetivo === opcion.valor ? null : opcion.valor)}
                disabled={analizando}
              >
                {opcion.texto}
              </button>
            ))}
          </div>
          {datos.desactualizada && (
            <Alerta tipo="aviso">Cambiaste tus resultados: vuelve a analizarlos para actualizar tus rutinas.</Alerta>
          )}
          <Boton tamano="compacto" cargando={analizando} onClick={() => void analizar()}>
            {analizado ? "Volver a analizar" : "Analizar mis resultados"}
          </Boton>
          {analizando && (
            <p className={estilos.cargando}>Leyendo tus resultados con IA… puede tardar hasta un minuto.</p>
          )}
        </section>
      )}

      {datos && analizado && !analizando && (
        <>
          <section className={estilos.resumen} aria-labelledby="rutina-resumen">
            <h2 id="rutina-resumen">Lo que dicen tus resultados</h2>
            <p>{datos.resumen}</p>
            {datos.cuidados && datos.cuidados.length > 0 && (
              <ul className={estilos.cuidados}>
                {datos.cuidados.map((cuidado) => (
                  <li key={cuidado}>{cuidado}</li>
                ))}
              </ul>
            )}
          </section>

          <section aria-labelledby="rutina-recomendadas">
            <h2 id="rutina-recomendadas" className={estilos.subtitulo}>
              Recomendadas para ti
            </h2>
            {datos.recomendadas && datos.recomendadas.length > 0 ? (
              <ul className={estilos.rutinas}>
                {datos.recomendadas.map((rutina, indice) => (
                  <TarjetaRutina
                    key={rutina.codigo}
                    rutina={rutina}
                    orden={indice}
                    alAbrir={() => setAbierta(rutina.codigo)}
                  />
                ))}
              </ul>
            ) : (
              <p className={estilos.ninguna}>Por ahora ninguna rutina del gimnasio encaja: consulta con tu entrenador.</p>
            )}
          </section>

          <p className={estilos.nota}>
            <IconoInfo tamano={16} />
            La IA te orienta, no reemplaza a tu médico. Ante cualquier molestia, detente y consulta.
          </p>
        </>
      )}

      {/* Las rutinas que el gimnasio publica para todos los socios, sin las que la IA restringe por su salud */}
      {catalogo && !analizando && (
        <section className={estilos.catalogo} aria-labelledby="rutina-catalogo">
          <h2 id="rutina-catalogo" className={estilos.subtitulo}>
            Rutinas del gimnasio
          </h2>
          {catalogo.rutinas.length === 0 ? (
            <p className={estilos.ninguna}>El gimnasio aún no publica rutinas. Pregunta en recepción.</p>
          ) : (
            <>
              {!catalogo.analizada && (
                <p className={estilos.ninguna}>
                  Analiza tus resultados: te marcamos las que te convienen y quitamos las que podrían afectar tu salud.
                </p>
              )}
              {objetivosDelCatalogo.length > 1 && (
                <div className={estilos.objetivos} role="group" aria-label="Filtrar por objetivo">
                  <button
                    type="button"
                    className={`${estilos.objetivo} ${filtro === null ? estilos.objetivoElegido : ""}`}
                    aria-pressed={filtro === null}
                    onClick={() => setFiltro(null)}
                  >
                    Todas
                  </button>
                  {objetivosDelCatalogo.map((opcion) => (
                    <button
                      key={opcion.valor}
                      type="button"
                      className={`${estilos.objetivo} ${filtro === opcion.valor ? estilos.objetivoElegido : ""}`}
                      aria-pressed={filtro === opcion.valor}
                      onClick={() => setFiltro(opcion.valor)}
                    >
                      {opcion.texto}
                    </button>
                  ))}
                </div>
              )}
              <ul className={estilos.rutinas}>
                {delCatalogo.map((rutina, indice) => (
                  <TarjetaRutina
                    key={rutina.codigo}
                    rutina={rutina}
                    orden={indice}
                    alAbrir={() => setAbierta(rutina.codigo)}
                  />
                ))}
              </ul>
            </>
          )}
        </section>
      )}

      {abierta && <DetalleRutina codigo={abierta} alCerrar={cerrarDetalle} />}
    </div>
  );
}
