import { useEffect, useState, type CSSProperties } from "react";
import { useSearchParams } from "react-router-dom";
import { DetalleComunicado } from "@/componentes/comunicados/DetalleComunicado";
import { FilaComunicado } from "@/componentes/comunicados/FilaComunicado";
import { FormularioComunicado } from "@/componentes/comunicados/FormularioComunicado";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoBuscar, IconoCheck, IconoComunicados, IconoEditar, IconoMas, IconoMensaje } from "@/componentes/ui/Iconos";
import type { AccionMenu } from "@/componentes/ui/MenuAcciones";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { CONSEJOS, FILTROS_VACIOS, TAMANOS_PAGINA } from "@/constantes/comunicados";
import { useSesion } from "@/hooks/useSesion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { comunicadosServicio } from "@/servicios/comunicadosServicio";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { Comunicado, FiltrosComunicados, PaginaComunicados, ResumenComunicados } from "@/tipos/comunicados";
import type { Sede } from "@/tipos/sedes";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearHace } from "@/utils/tiempo";
import estilos from "./Comunicados.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; comunicado: Comunicado }
  | { tipo: "detalle"; comunicado: Comunicado }
  | { tipo: "archivar"; comunicado: Comunicado }
  | { tipo: "eliminar"; comunicado: Comunicado };

const ESPERA_BUSQUEDA_MS = 300;
const MOTIVO_GENERAL = "Es de la gerencia general";

/**
 * Comunicados para los socios: tarjetas, filtros y la lista paginada, con consejos y la última actividad al lado.
 * Cada sede publica en la suya; la administración general, en todas o en una. El back calcula el estado con las
 * fechas, aplica el alcance y valida; aquí solo se muestra y se envía.
 */
export function Comunicados() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const [parametros, setParametros] = useSearchParams();
  const [lista, setLista] = useState<PaginaComunicados | null>(null);
  const [errorLista, setErrorLista] = useState<ErrorApi | null>(null);
  const [resumen, setResumen] = useState<ResumenComunicados | null>(null);
  const [sedes, setSedes] = useState<Sede[] | null>(null);
  const [version, setVersion] = useState(0);
  const [filtros, setFiltros] = useState<FiltrosComunicados>(FILTROS_VACIOS);
  const [busqueda, setBusqueda] = useState("");
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS_PAGINA[0]);
  const [ventana, setVentana] = useState<Ventana | null>(() => (parametros.has("nuevo") ? { tipo: "alta" } : null));
  const [procesando, setProcesando] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  // ?nuevo (desde Inicio) solo sirve para entrar
  useEffect(() => {
    if (parametros.size) setParametros({}, { replace: true });
  }, [parametros, setParametros]);

  useEffect(() => {
    const texto = busqueda.trim();
    const espera = window.setTimeout(() => {
      setFiltros((actuales) => (actuales.busqueda === texto ? actuales : { ...actuales, busqueda: texto }));
      setPagina(1);
    }, ESPERA_BUSQUEDA_MS);
    return () => window.clearTimeout(espera);
  }, [busqueda]);

  useEffect(() => {
    if (!general) return;
    const control = new AbortController();
    sedesServicio
      .listar({ signal: control.signal })
      .then(setSedes)
      .catch(() => setSedes([]));
    return () => control.abort();
  }, [general]);

  useEffect(() => {
    const control = new AbortController();
    comunicadosServicio
      .listar(filtros, pagina, porPagina, { signal: control.signal })
      .then((datos) => {
        setLista(datos);
        setErrorLista(null);
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorLista(ErrorApi.desde(error));
      });
    return () => control.abort();
  }, [filtros, pagina, porPagina, version]);

  useEffect(() => {
    const control = new AbortController();
    comunicadosServicio
      .resumen(filtros.sede, { signal: control.signal })
      .then(setResumen)
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setResumen(null);
      });
    return () => control.abort();
  }, [filtros.sede, version]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  const recargar = () => setVersion((valor) => valor + 1);

  function filtrar(nuevos: Partial<FiltrosComunicados>) {
    setFiltros((actuales) => ({ ...actuales, ...nuevos }));
    setPagina(1);
  }

  async function ejecutar(accion: () => Promise<unknown>, exito: [string, string], fallo: string) {
    setProcesando(true);
    try {
      await accion();
      recargar();
      avisar("exito", ...exito);
    } catch (error) {
      avisar("error", fallo, mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(false);
      setVentana((actual) => (actual?.tipo === "archivar" || actual?.tipo === "eliminar" ? null : actual));
    }
  }

  function accionesDe(comunicado: Comunicado): AccionMenu[] {
    const motivo = comunicado.editable ? undefined : MOTIVO_GENERAL;
    const sinPublicar = comunicado.estado === "borrador" || comunicado.estado === "programado";
    const duplicar: AccionMenu = {
      etiqueta: "Duplicar",
      onElegir: () =>
        void ejecutar(
          () => comunicadosServicio.duplicar(comunicado.identificador),
          ["Comunicado duplicado", "La copia quedó como borrador."],
          "No se pudo duplicar",
        ),
    };
    if (comunicado.estado === "archivado") return [duplicar];
    const editar: AccionMenu = {
      etiqueta: "Editar",
      motivo,
      onElegir: () => setVentana({ tipo: "edicion", comunicado }),
    };
    if (sinPublicar) {
      return [
        editar,
        {
          etiqueta: "Publicar ahora",
          motivo,
          onElegir: () =>
            void ejecutar(
              () => comunicadosServicio.publicar(comunicado.identificador),
              ["Comunicado publicado", `${comunicado.titulo} ya está visible para los socios.`],
              "No se pudo publicar",
            ),
        },
        duplicar,
        { etiqueta: "Eliminar", peligro: true, motivo, onElegir: () => setVentana({ tipo: "eliminar", comunicado }) },
      ];
    }
    return [
      editar,
      duplicar,
      { etiqueta: "Archivar", peligro: true, motivo, onElegir: () => setVentana({ tipo: "archivar", comunicado }) },
    ];
  }

  if (!lista && !errorLista) return <PantallaCarga mensaje="Cargando los comunicados…" />;

  const hayFiltros =
    busqueda.trim() !== "" ||
    filtros.estado !== "" ||
    filtros.sede !== "" ||
    filtros.periodo !== FILTROS_VACIOS.periodo;
  const sinComunicados = resumen?.total === 0 && !filtros.sede;
  const sedesActivas = sedes ? sedes.filter((sede) => sede.activa) : null;
  const sedePropia = sedeDe(administrador)?.nombre;
  const abrirAlta = () => setVentana({ tipo: "alta" });

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Comunicados</h1>
          <p className={estilos.subtitulo}>
            {general
              ? "Gestiona los mensajes y avisos para tus socios."
              : `Gestiona los mensajes y avisos para los socios de ${sedePropia ?? "tu sede"}.`}
          </p>
        </div>
        <Boton tamano="compacto" icono={<IconoMas />} onClick={abrirAlta}>
          Nuevo comunicado
        </Boton>
      </header>

      <div className={estilos.tarjetas}>
        <TarjetaIndicador
          titulo="Total comunicados"
          Icono={IconoMensaje}
          valor={resumen?.total_mes ?? null}
          detalle="En el último mes"
          vacio="No se pudo cargar."
          retraso={60}
        />
        <TarjetaIndicador
          titulo="Publicados"
          Icono={IconoCheck}
          valor={resumen?.publicados ?? null}
          detalle="Visibles para socios"
          vacio="No se pudo cargar."
          retraso={120}
        />
        <TarjetaIndicador
          titulo="Borradores"
          Icono={IconoEditar}
          valor={resumen?.borradores ?? null}
          detalle={
            resumen?.programados
              ? `Pendientes de publicar · ${resumen.programados} ${resumen.programados === 1 ? "programado" : "programados"}`
              : "Pendientes de publicar"
          }
          vacio="No se pudo cargar."
          retraso={180}
        />
      </div>

      <div className={`${estilos.filtros} anim-entrar-arriba`} style={{ "--retraso": "240ms" } as CSSProperties}>
        <label className={estilos.buscador}>
          <IconoBuscar />
          <span className="solo-lectores">Buscar comunicados</span>
          <input
            type="search"
            value={busqueda}
            onChange={(evento) => setBusqueda(evento.target.value)}
            placeholder="Buscar comunicados…"
          />
        </label>
        {general && (
          <label className={estilos.selector}>
            <span className="solo-lectores">Sede</span>
            <select value={filtros.sede} onChange={(evento) => filtrar({ sede: evento.target.value })}>
              <option value="">Todas las sedes</option>
              {(sedes ?? []).map((sede) => (
                <option key={sede.identificador} value={sede.identificador}>
                  {sede.nombre}
                </option>
              ))}
            </select>
          </label>
        )}
        <label className={estilos.selector}>
          <span className="solo-lectores">Estado</span>
          <select
            value={filtros.estado}
            onChange={(evento) => filtrar({ estado: evento.target.value as FiltrosComunicados["estado"] })}
          >
            <option value="">Todos los estados</option>
            {(resumen?.opciones.estados ?? []).map((opcion) => (
              <option key={opcion.valor} value={opcion.valor}>
                {opcion.texto}
              </option>
            ))}
          </select>
        </label>
        <label className={estilos.selector}>
          <span className="solo-lectores">Periodo</span>
          <select value={filtros.periodo} onChange={(evento) => filtrar({ periodo: evento.target.value })}>
            {(resumen?.opciones.periodos ?? []).map((opcion) => (
              <option key={opcion.valor} value={opcion.valor}>
                {opcion.texto}
              </option>
            ))}
            <option value="">Todo el tiempo</option>
          </select>
        </label>
        {hayFiltros && (
          <button
            type="button"
            className={estilos.limpiar}
            onClick={() => {
              setBusqueda("");
              filtrar(FILTROS_VACIOS);
            }}
          >
            Limpiar
          </button>
        )}
      </div>

      <div className={estilos.contenido}>
        <div className={estilos.principal}>
          {errorLista ? (
            <Alerta>
              {mensajeParaMostrar(errorLista)}{" "}
              <button type="button" className={estilos.reintentar} onClick={recargar}>
                Reintentar
              </button>
            </Alerta>
          ) : sinComunicados ? (
            <div className={`${estilos.vacio} anim-entrar-arriba`}>
              <span className={estilos.iconoVacio}>
                <IconoComunicados tamano={64} />
              </span>
              <h2>Aún no hay comunicados</h2>
              <p>Crea tu primer comunicado para mantener informados a tus socios.</p>
              <Boton tamano="compacto" icono={<IconoMas />} onClick={abrirAlta}>
                Crear comunicado
              </Boton>
            </div>
          ) : (
            lista && (
              <>
                {lista.resultados.length === 0 ? (
                  <p className={estilos.sinResultados}>Ningún comunicado coincide con los filtros.</p>
                ) : (
                  <div className={estilos.lista}>
                    {lista.resultados.map((comunicado, i) => (
                      <FilaComunicado
                        key={comunicado.identificador}
                        comunicado={comunicado}
                        acciones={accionesDe(comunicado)}
                        onAbrir={() => setVentana({ tipo: "detalle", comunicado })}
                        retraso={Math.min(i, 8) * 40}
                      />
                    ))}
                  </div>
                )}
                <PiePaginacion
                  pagina={lista.pagina}
                  paginas={lista.paginas}
                  total={lista.total}
                  desde={lista.desde}
                  hasta={lista.hasta}
                  porPagina={porPagina}
                  tamanos={TAMANOS_PAGINA}
                  singular="comunicado"
                  plural="comunicados"
                  onCambiarPagina={setPagina}
                  onCambiarPorPagina={(tamano) => {
                    setPorPagina(tamano);
                    setPagina(1);
                  }}
                />
              </>
            )
          )}
        </div>

        <aside className={estilos.lateral}>
          <section className={estilos.caja} aria-labelledby="titulo-consejos">
            <h2 id="titulo-consejos" className={estilos.tituloCaja}>
              Consejos rápidos
            </h2>
            <ul className={estilos.consejos}>
              {CONSEJOS.map((consejo) => (
                <li key={consejo}>{consejo}</li>
              ))}
            </ul>
          </section>
          <section className={estilos.caja} aria-labelledby="titulo-actividad">
            <h2 id="titulo-actividad" className={estilos.tituloCaja}>
              Última actividad
            </h2>
            {!resumen ? (
              <p className={estilos.textoCaja}>No se pudo cargar la actividad.</p>
            ) : resumen.actividad.length === 0 ? (
              <p className={estilos.textoCaja}>No hay actividad reciente.</p>
            ) : (
              <ol className={estilos.actividad}>
                {resumen.actividad.map((evento, i) => (
                  <li key={`${evento.fecha}-${i}`}>
                    <p>{evento.accion}</p>
                    <small>
                      {evento.responsable} · <time dateTime={evento.fecha}>{formatearHace(evento.fecha)}</time>
                    </small>
                  </li>
                ))}
              </ol>
            )}
          </section>
        </aside>
      </div>

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && resumen && (!general || sedesActivas) && (
        <FormularioComunicado
          comunicado={ventana.tipo === "edicion" ? ventana.comunicado : undefined}
          tipos={resumen.opciones.tipos}
          sedes={general ? sedesActivas : null}
          sedePropia={sedePropia}
          onActualizado={recargar}
          onCerrar={() => setVentana(null)}
          onGuardado={(comunicado, creado) => {
            setVentana(null);
            recargar();
            const titulo = !creado
              ? "Cambios guardados"
              : { publicado: "Comunicado publicado", programado: "Comunicado programado" }[
                  comunicado.estado as "publicado" | "programado"
                ] ?? "Borrador guardado";
            avisar("exito", titulo, comunicado.titulo);
          }}
        />
      )}

      {ventana?.tipo === "detalle" && (
        <DetalleComunicado
          comunicado={ventana.comunicado}
          version={version}
          conHistorial={general}
          onEditar={(comunicado) => setVentana({ tipo: "edicion", comunicado })}
          onCerrar={() => setVentana(null)}
        />
      )}

      {(ventana?.tipo === "archivar" || ventana?.tipo === "eliminar") && (
        <Dialogo
          titulo={ventana.tipo === "archivar" ? "¿Archivar este comunicado?" : "¿Eliminar este comunicado?"}
          bloqueado={procesando}
          onCerrar={() => setVentana(null)}
        >
          <div className={estilos.advertencia}>
            <p>
              <strong>{ventana.comunicado.titulo}</strong>{" "}
              {ventana.tipo === "archivar"
                ? "dejará de verse en la app de los socios. Su historial se conserva."
                : "se borrará: aún no se publicó, así que ningún socio lo vio."}
            </p>
          </div>
          <div className={estilos.accionesDialogo}>
            <Boton variante="discreto" onClick={() => setVentana(null)} deshabilitado={procesando}>
              Cancelar
            </Boton>
            <Boton
              variante="peligro"
              tamano="compacto"
              cargando={procesando}
              onClick={() => {
                const { comunicado } = ventana;
                void (ventana.tipo === "archivar"
                  ? ejecutar(
                      () => comunicadosServicio.archivar(comunicado.identificador),
                      ["Comunicado archivado", `${comunicado.titulo} ya no se ve en la app.`],
                      "No se pudo archivar",
                    )
                  : ejecutar(
                      () => comunicadosServicio.eliminar(comunicado.identificador),
                      ["Comunicado eliminado", comunicado.titulo],
                      "No se pudo eliminar",
                    ));
              }}
            >
              {ventana.tipo === "archivar" ? "Archivar" : "Eliminar"}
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
