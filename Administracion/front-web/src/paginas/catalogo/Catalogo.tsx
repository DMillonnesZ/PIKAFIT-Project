import { useCallback, useEffect, useState, type CSSProperties } from "react";
import { DetalleRutina } from "@/componentes/catalogo/DetalleRutina";
import { DialogoClasificacion } from "@/componentes/catalogo/DialogoClasificacion";
import { FormularioRutina } from "@/componentes/catalogo/FormularioRutina";
import { PanelClasificacion } from "@/componentes/catalogo/PanelClasificacion";
import { TarjetaRutina } from "@/componentes/catalogo/TarjetaRutina";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import {
  IconoBuscar,
  IconoCatalogo,
  IconoFlechaDerecha,
  IconoMarcador,
  IconoMas,
  IconoSedes,
  IconoUsuarios,
} from "@/componentes/ui/Iconos";
import { MenuFiltros } from "@/componentes/ui/MenuFiltros";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { useAlDejarDeEscribir } from "@/hooks/useAlDejarDeEscribir";
import { useSesion } from "@/hooks/useSesion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { rutinasServicio } from "@/servicios/rutinasServicio";
import { sedesServicio } from "@/servicios/sedesServicio";
import type {
  Atajo,
  Clasificacion,
  FiltrosRutinas,
  PaginaRutinas,
  PerfilClasificacion,
  ResumenRutinas,
  Rutina,
} from "@/tipos/rutinas";
import type { Sede } from "@/tipos/sedes";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Catalogo.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; rutina: Rutina }
  | { tipo: "detalle"; rutina: Rutina }
  | { tipo: "eliminar"; rutina: Rutina }
  | { tipo: "clasificacion" };

const FILTROS_VACIOS: FiltrosRutinas = { busqueda: "", objetivo: "", nivel: "", sede: "" };
const TAMANOS_PAGINA = [6, 12, 24] as const;
const RECOMENDADAS = 3;

/**
 * Catálogo de rutinas de todas las sedes: búsqueda, atajos por objetivo y nivel, las destacadas (o todas, o las
 * propias) y, al lado, la clasificación de un perfil de ejemplo. Subir y editar rutinas, sus GIF o videos y la
 * clasificación los resuelve el back; aquí solo se muestran.
 */
export function Catalogo() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const [resumen, setResumen] = useState<ResumenRutinas | null>(null);
  const [lista, setLista] = useState<PaginaRutinas | null>(null);
  const [errorLista, setErrorLista] = useState<ErrorApi | null>(null);
  const [sedes, setSedes] = useState<Sede[] | null>(null);
  const [filtros, setFiltros] = useState<FiltrosRutinas>(FILTROS_VACIOS);
  const [busqueda, setBusqueda] = useState("");
  const [mias, setMias] = useState(false);
  const [verTodas, setVerTodas] = useState(false);
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS_PAGINA[0]);
  const [perfil, setPerfil] = useState<PerfilClasificacion | null>(null);
  const [clasificacion, setClasificacion] = useState<Clasificacion | null>(null);
  const [errorClasificacion, setErrorClasificacion] = useState(false);
  const [version, setVersion] = useState(0); // sube tras cada cambio: recarga grilla, totales y clasificación
  const [ventana, setVentana] = useState<Ventana | null>(null);
  const [procesando, setProcesando] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  const filtrando = Boolean(filtros.busqueda || filtros.objetivo || filtros.nivel || filtros.sede);
  // Sin filtros: una vista corta con las destacadas primero y luego las más nuevas (el back las ordena así)
  const vistaCorta = !filtrando && !mias && !verTodas;

  // La búsqueda se manda al back cuando se deja de escribir
  useAlDejarDeEscribir(busqueda, (texto) => {
    if (texto === filtros.busqueda) return;
    setFiltros({ ...filtros, busqueda: texto });
    setPagina(1);
  });

  // Sedes: para filtrar el catálogo y, la gerencia general, para elegir dónde va la rutina
  useEffect(() => {
    const control = new AbortController();
    sedesServicio
      .listar({ signal: control.signal })
      .then(setSedes)
      .catch(() => setSedes([]));
    return () => control.abort();
  }, []);

  useEffect(() => {
    const control = new AbortController();
    rutinasServicio
      .resumen({ signal: control.signal })
      .then(setResumen)
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setResumen(null);
      });
    return () => control.abort();
  }, [version]);

  useEffect(() => {
    const control = new AbortController();
    rutinasServicio
      .listar(
        { ...filtros, mias },
        vistaCorta ? 1 : pagina,
        vistaCorta ? TAMANOS_PAGINA[0] : porPagina,
        {
          signal: control.signal,
        },
      )
      .then((resultado) => {
        setLista(resultado);
        setErrorLista(null);
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorLista(ErrorApi.desde(error));
      });
    return () => control.abort();
  }, [filtros, mias, vistaCorta, pagina, porPagina, version]);

  useEffect(() => {
    const control = new AbortController();
    rutinasServicio
      .clasificar(perfil, RECOMENDADAS, { signal: control.signal })
      .then((resultado) => {
        setClasificacion(resultado);
        setErrorClasificacion(false);
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorClasificacion(true);
      });
    return () => control.abort();
  }, [perfil, version]);

  const recargar = useCallback(() => setVersion((valor) => valor + 1), []);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  function filtrar(nuevos: Partial<FiltrosRutinas>) {
    setFiltros((actuales) => ({ ...actuales, ...nuevos }));
    setPagina(1);
  }

  function elegirAtajo(atajo: Atajo | null) {
    if (atajo === null) {
      filtrar({ objetivo: "", nivel: "" });
      return;
    }
    const actual = filtros[atajo.clave] === atajo.valor;
    filtrar({ [atajo.clave]: actual ? "" : atajo.valor });
  }

  async function eliminar(rutina: Rutina) {
    setProcesando(true);
    try {
      await rutinasServicio.eliminar(rutina.identificador);
      recargar();
      avisar("exito", "Rutina eliminada", `${rutina.nombre} ya no está en el catálogo.`);
    } catch (error) {
      avisar("error", "No se pudo eliminar la rutina", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  if (!lista && !errorLista) return <PantallaCarga mensaje="Cargando el catálogo…" />;

  const sedesActivas = sedes ? sedes.filter((sede) => sede.activa) : null;
  const sedePropia = sedeDe(administrador)?.nombre;
  const catalogoVacio = resumen?.total === 0;
  const atajos = resumen?.opciones.atajos ?? [];
  const titulo = mias
    ? "Mis rutinas"
    : filtrando
      ? "Resultados"
      : vistaCorta
        ? "Rutinas destacadas"
        : "Todas las rutinas";
  const subtitulo = mias
    ? "Las rutinas que subiste."
    : vistaCorta
      ? "Primero las verificadas por la gerencia y luego las más nuevas de la red."
      : "Rutinas subidas por todas las sedes de la red.";

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Catálogo de rutinas</h1>
          <p className={estilos.subtitulo}>
            Explora rutinas de todas las sedes. Sube las tuyas con GIFs y deja que la IA las
            recomiende según los resultados de cada socio.
          </p>
        </div>
        <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
          Subir rutina
        </Boton>
      </header>

      <div
        className={`${estilos.barra} anim-entrar-arriba`}
        style={{ "--retraso": "80ms" } as CSSProperties}
      >
        <label className={estilos.buscador}>
          <IconoBuscar />
          <span className="solo-lectores">Buscar rutina</span>
          <input
            type="search"
            value={busqueda}
            onChange={(evento) => setBusqueda(evento.target.value)}
            placeholder="Buscar rutinas, ejercicios o sedes…"
          />
        </label>
        <MenuFiltros
          etiqueta="Filtros del catálogo"
          valores={filtros}
          onCambiar={filtrar}
          categorias={[
            {
              clave: "sede",
              etiqueta: "Sede",
              Icono: IconoSedes,
              varias: true,
              opciones: (sedes ?? []).map((sede) => ({
                valor: sede.identificador,
                texto: sede.nombre,
              })),
            },
            {
              clave: "nivel",
              etiqueta: "Nivel",
              Icono: IconoUsuarios,
              varias: true,
              opciones: resumen?.opciones.niveles ?? [],
            },
          ]}
          hayOtros={busqueda.trim() !== ""}
          onLimpiar={() => {
            setBusqueda("");
            filtrar(FILTROS_VACIOS);
          }}
        />
        <button
          type="button"
          className={`${estilos.mias} ${mias ? estilos.activo : ""}`}
          aria-pressed={mias}
          onClick={() => {
            setMias(!mias);
            setPagina(1);
          }}
        >
          <IconoMarcador />
          Mis rutinas
          {resumen && resumen.mias > 0 && <span className={estilos.cuenta}>{resumen.mias}</span>}
        </button>
      </div>

      <div
        className={`${estilos.atajos} anim-entrar-arriba`}
        style={{ "--retraso": "140ms" } as CSSProperties}
        role="group"
        aria-label="Objetivo y nivel"
      >
        <button
          type="button"
          className={`${estilos.atajo} ${!filtros.objetivo && !filtros.nivel ? estilos.atajoActivo : ""}`}
          aria-pressed={!filtros.objetivo && !filtros.nivel}
          onClick={() => elegirAtajo(null)}
        >
          Todos
        </button>
        {atajos.map((atajo) => {
          const activo = filtros[atajo.clave] === atajo.valor;
          return (
            <button
              key={`${atajo.clave}-${atajo.valor}`}
              type="button"
              className={`${estilos.atajo} ${activo ? estilos.atajoActivo : ""}`}
              aria-pressed={activo}
              onClick={() => elegirAtajo(atajo)}
            >
              {atajo.texto}
            </button>
          );
        })}
      </div>

      <div className={estilos.contenido}>
        <section
          className={`${estilos.rutinas} anim-entrar-arriba`}
          style={{ "--retraso": "200ms" } as CSSProperties}
          aria-labelledby="titulo-rutinas"
        >
          <header className={estilos.cabeceraRutinas}>
            <h2 id="titulo-rutinas">{titulo}</h2>
            <p>{subtitulo}</p>
          </header>

          {errorLista ? (
            <Alerta>
              {mensajeParaMostrar(errorLista)}{" "}
              <button type="button" className={estilos.reintentar} onClick={recargar}>
                Reintentar
              </button>
            </Alerta>
          ) : catalogoVacio ? (
            <div className={estilos.vacio}>
              <span className={estilos.iconoVacio}>
                <IconoCatalogo tamano={32} />
              </span>
              <h3>Aún no hay rutinas</h3>
              <p>Sube la primera: cada ejercicio va con su máquina y su foto, GIF o video.</p>
              <Boton
                tamano="compacto"
                icono={<IconoMas />}
                onClick={() => setVentana({ tipo: "alta" })}
              >
                Subir la primera rutina
              </Boton>
            </div>
          ) : (
            lista && (
              <>
                {lista.resultados.length === 0 ? (
                  <p className={estilos.sinResultados}>
                    {mias ? "Aún no subiste rutinas." : "Ninguna rutina coincide con la búsqueda."}
                  </p>
                ) : (
                  <div className={estilos.grilla}>
                    {lista.resultados.map((rutina, i) => (
                      <TarjetaRutina
                        key={rutina.identificador}
                        rutina={rutina}
                        retraso={Math.min(i, 8) * 40}
                        onAbrir={() => setVentana({ tipo: "detalle", rutina })}
                      />
                    ))}
                  </div>
                )}
                {vistaCorta ? (
                  lista.total > lista.resultados.length && (
                    <button
                      type="button"
                      className={estilos.verTodas}
                      onClick={() => setVerTodas(true)}
                    >
                      Ver todas las rutinas
                      <IconoFlechaDerecha />
                    </button>
                  )
                ) : (
                  <>
                    <PiePaginacion
                      pagina={lista.pagina}
                      paginas={lista.paginas}
                      porPagina={porPagina}
                      tamanos={TAMANOS_PAGINA}
                      onCambiarPagina={setPagina}
                      onCambiarPorPagina={(tamano) => {
                        setPorPagina(tamano);
                        setPagina(1);
                      }}
                    />
                    {verTodas && !filtrando && !mias && (
                      <button
                        type="button"
                        className={estilos.verTodas}
                        onClick={() => {
                          setVerTodas(false);
                          setPagina(1);
                        }}
                      >
                        Ver solo las destacadas
                      </button>
                    )}
                  </>
                )}
              </>
            )
          )}
        </section>

        <PanelClasificacion
          clasificacion={clasificacion}
          conError={errorClasificacion}
          onVerClasificacion={() => setVentana({ tipo: "clasificacion" })}
          onAbrirRutina={(rutina) => setVentana({ tipo: "detalle", rutina })}
        />
      </div>

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") &&
        resumen &&
        (!general || sedesActivas) && (
          <FormularioRutina
            rutina={ventana.tipo === "edicion" ? ventana.rutina : undefined}
            opciones={resumen.opciones}
            generacionIa={resumen.generacion_ia}
            sedes={general ? sedesActivas : null}
            sedePropia={sedePropia}
            onCerrar={() => setVentana(null)}
            onActualizado={recargar}
            onGuardado={(rutina, creada) => {
              setVentana({ tipo: "detalle", rutina });
              recargar();
              avisar(
                "exito",
                creada ? "Rutina subida" : "Cambios guardados",
                `${rutina.nombre} · ${rutina.ejercicios.length} ${rutina.ejercicios.length === 1 ? "ejercicio" : "ejercicios"}`,
              );
            }}
          />
        )}

      {ventana?.tipo === "detalle" && resumen && (
        <DetalleRutina
          key={ventana.rutina.identificador}
          rutina={ventana.rutina}
          puedeDestacar={resumen.puede_destacar}
          generacionIa={resumen.generacion_ia}
          maximoMb={resumen.opciones.maximo_medio_mb}
          onEditar={(rutina) => setVentana({ tipo: "edicion", rutina })}
          onEliminar={(rutina) => setVentana({ tipo: "eliminar", rutina })}
          onCambiado={recargar}
          onCerrar={() => setVentana(null)}
        />
      )}

      {ventana?.tipo === "clasificacion" && clasificacion && resumen && (
        <DialogoClasificacion
          perfil={clasificacion.perfil}
          objetivos={resumen.opciones.objetivos}
          onProbado={setPerfil}
          onAbrirRutina={(rutina) => setVentana({ tipo: "detalle", rutina })}
          onCerrar={() => setVentana(null)}
        />
      )}

      {ventana?.tipo === "eliminar" && (
        <Dialogo
          titulo="¿Eliminar esta rutina?"
          bloqueado={procesando}
          onCerrar={() => setVentana(null)}
        >
          <div className={estilos.advertencia}>
            <p>
              <strong>{ventana.rutina.nombre}</strong> saldrá del catálogo.
            </p>
            <ul>
              <li>Deja de recomendarse a los socios.</li>
              <li>Se borran los GIF y videos de sus ejercicios.</li>
              <li>Su historial se conserva en la bitácora.</li>
            </ul>
          </div>
          <div className={estilos.accionesDialogo}>
            <Boton variante="discreto" onClick={() => setVentana(null)} deshabilitado={procesando}>
              Cancelar
            </Boton>
            <Boton
              variante="peligro"
              tamano="compacto"
              cargando={procesando}
              onClick={() => void eliminar(ventana.rutina)}
            >
              Eliminar rutina
            </Boton>
          </div>
        </Dialogo>
      )}

      {aviso && (
        <Notificacion
          key={aviso.id}
          tipo={aviso.tipo}
          titulo={aviso.titulo}
          mensaje={aviso.mensaje}
          duracion={aviso.tipo === "error" ? 6000 : 4000}
          onCerrar={() => setAviso(null)}
        />
      )}
    </section>
  );
}
