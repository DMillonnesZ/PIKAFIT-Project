import { useEffect, useState, type ComponentType } from "react";
import { useSearchParams } from "react-router-dom";
import { Bloque } from "@/componentes/inicio/Bloque";
import { GraficaDona } from "@/componentes/inicio/GraficaDona";
import { GraficaLineas, LeyendaSeries } from "@/componentes/inicio/GraficaLineas";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { GraficaBarras } from "@/componentes/inicio/GraficaBarras";
import { FiltrosActividad } from "@/componentes/reportes/FiltrosActividad";
import { FiltrosAsistencias } from "@/componentes/reportes/FiltrosAsistencias";
import { guardarReporte } from "@/componentes/reportes/guardarReporte";
import { MapaHorario } from "@/componentes/reportes/MapaHorario";
import { ReportesRecientes } from "@/componentes/reportes/ReportesRecientes";
import { SelectorRango } from "@/componentes/reportes/SelectorRango";
import { TablaAsistencias } from "@/componentes/reportes/TablaAsistencias";
import { TablaReporte } from "@/componentes/reportes/TablaReporte";
import { Alerta } from "@/componentes/ui/Alerta";
import {
  IconoBillete,
  IconoCalendarioCheck,
  IconoCheck,
  IconoDescargar,
  IconoMaletin,
  IconoPersonal,
  IconoPesa,
  IconoQr,
  IconoRayo,
  IconoReloj,
  IconoRenovar,
  IconoReportes,
  IconoSedes,
  IconoTendenciaSube,
  IconoUsuarioMas,
  IconoUsuarioMenos,
  IconoUsuarios,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import { LogoArchivo } from "@/componentes/ui/LogoArchivo";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { Selector } from "@/componentes/ui/Selector";
import { FILTROS_ACTIVIDAD_VACIOS, FILTROS_ASISTENCIAS_VACIOS } from "@/constantes/reportes";
import { useSesion } from "@/hooks/useSesion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { reportesServicio } from "@/servicios/reportesServicio";
import { sedesServicio } from "@/servicios/sedesServicio";
import type {
  Agrupado,
  DatosReporte,
  FiltroRango,
  FiltrosActividad as FiltrosBitacora,
  FiltrosAsistencias as Filtros,
  FormatoReporte,
  OpcionesReportes,
  ReporteGenerado,
  TipoReporte,
} from "@/tipos/reportes";
import type { Sede } from "@/tipos/sedes";
import { esGeneral } from "@/utils/alcance";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Reportes.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Icono = ComponentType<PropsIcono>;

const ICONOS_PESTANA: Record<TipoReporte, Icono> = {
  resumen: IconoReportes,
  socios: IconoUsuarios,
  ventas: IconoBillete,
  asistencias: IconoQr,
  actividad: IconoTendenciaSube,
  personal: IconoPersonal,
  instalaciones: IconoSedes,
};

/** Icono de cada una de las 4 tarjetas, en el orden en que las manda el back. */
const ICONOS_TARJETAS: Record<TipoReporte, Icono[]> = {
  resumen: [IconoUsuarios, IconoBillete, IconoCalendarioCheck, IconoRenovar],
  socios: [IconoUsuarioMas, IconoRenovar, IconoUsuarioMenos, IconoUsuarios],
  ventas: [IconoBillete, IconoCalendarioCheck, IconoTendenciaSube, IconoRenovar],
  asistencias: [IconoQr, IconoUsuarios, IconoTendenciaSube, IconoCalendarioCheck],
  actividad: [IconoRayo, IconoPersonal, IconoReportes, IconoReloj],
  personal: [IconoPersonal, IconoCheck, IconoReloj, IconoUsuarioMenos],
  instalaciones: [IconoSedes, IconoPesa, IconoCheck, IconoMaletin],
};

const SOLO_EMPRESA: readonly TipoReporte[] = ["actividad", "personal"];
const TAMANOS = [10, 20, 50] as const;
const COLORES_DONA = ["var(--color-primario)", "#bdb700", "#7d7900", "#9a9a9a", "#5a5a5a"];
const AMARILLO = "var(--color-primario)";

function lista(valor: unknown): Agrupado[] {
  return Array.isArray(valor) ? (valor as Agrupado[]) : [];
}

/**
 * Reportes del gimnasio: pestañas con tarjetas, gráficas y tablas del rango elegido, la descarga en Excel o PDF y los
 * reportes recientes. El back calcula todo (con el alcance de la cuenta) y arma los archivos; aquí solo se muestra.
 */
export function Reportes() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const [parametros, setParametros] = useSearchParams();
  const [opciones, setOpciones] = useState<OpcionesReportes | null>(null);
  const [errorOpciones, setErrorOpciones] = useState(false);
  const [pestana, setPestana] = useState<TipoReporte>(() => (parametros.get("pestana") as TipoReporte) || "resumen");
  const [rango, setRango] = useState<FiltroRango>({ rango: "30_dias", desde: "", hasta: "" });
  const [sede, setSede] = useState("");
  const [sedes, setSedes] = useState<Sede[]>([]);
  const [filtros, setFiltros] = useState<Filtros>(FILTROS_ASISTENCIAS_VACIOS);
  // Bitácora: ?registro=<id> llega desde el detalle de un plan, clínica o comunicado ("Ver historial")
  const [filtrosActividad, setFiltrosActividad] = useState<FiltrosBitacora>(() => ({
    ...FILTROS_ACTIVIDAD_VACIOS,
    registro: parametros.get("registro") ?? "",
  }));
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS[0]);
  const [datos, setDatos] = useState<DatosReporte | null>(null);
  const [errorDatos, setErrorDatos] = useState<ErrorApi | null>(null);
  const [cargada, setCargada] = useState(""); // consulta de los datos que se ven (si difiere, se están actualizando)
  const [reintento, setReintento] = useState(0);
  const [descargando, setDescargando] = useState<FormatoReporte | null>(null);
  const [versionRecientes, setVersionRecientes] = useState(0);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  // ?pestana=actividad (desde Inicio o el detalle de un registro) solo sirve para entrar
  useEffect(() => {
    if (parametros.size) setParametros({}, { replace: true });
  }, [parametros, setParametros]);

  useEffect(() => {
    const control = new AbortController();
    reportesServicio
      .opciones({ signal: control.signal })
      .then((datosOpciones) => {
        setOpciones(datosOpciones);
        setPestana((actual) => (datosOpciones.tipos.some((tipo) => tipo.valor === actual) ? actual : "resumen"));
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorOpciones(true);
      });
    if (general) {
      sedesServicio
        .listar({ signal: control.signal })
        .then(setSedes)
        .catch(() => setSedes([]));
    }
    return () => control.abort();
  }, [general]);

  const sedeEfectiva = SOLO_EMPRESA.includes(pestana) ? "" : sede;
  // Plan y estado solo filtran Asistencias; módulo, acción, responsable y registro, Actividad
  const extra =
    pestana === "asistencias" ? filtros : pestana === "actividad" ? filtrosActividad : FILTROS_ASISTENCIAS_VACIOS;

  const consulta = JSON.stringify([pestana, rango, sedeEfectiva, extra, pagina, porPagina, reintento]);
  const cargando = cargada !== consulta;

  useEffect(() => {
    if (!opciones) return;
    const control = new AbortController();
    const actual = JSON.stringify([pestana, rango, sedeEfectiva, extra, pagina, porPagina, reintento]);
    reportesServicio
      .datos(pestana, rango, sedeEfectiva, pagina, porPagina, extra, { signal: control.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setErrorDatos(null);
        setCargada(actual);
      })
      .catch((error: unknown) => {
        if (esCancelacion(error)) return;
        setErrorDatos(ErrorApi.desde(error));
        setCargada(actual);
      });
    return () => control.abort();
  }, [opciones, pestana, rango, sedeEfectiva, extra, pagina, porPagina, reintento]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  function cambiarPestana(tipo: TipoReporte) {
    setPestana(tipo);
    setPagina(1);
    setDatos(null);
  }

  async function bajar(reporte: ReporteGenerado) {
    try {
      await guardarReporte(reporte);
    } catch {
      avisar("error", "No se pudo descargar", "Inténtalo de nuevo en unos segundos.");
    }
  }

  async function descargar(formato: FormatoReporte) {
    setDescargando(formato);
    try {
      const reporte = await reportesServicio.generar(pestana, formato, rango, sedeEfectiva, extra);
      await guardarReporte(reporte);
      setVersionRecientes((valor) => valor + 1);
      avisar("exito", "Reporte descargado", `${reporte.nombre} en ${reporte.formato_texto}.`);
    } catch (error) {
      avisar("error", "No se pudo generar el reporte", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setDescargando(null);
    }
  }

  if (errorOpciones) {
    return (
      <section className={estilos.pagina}>
        <Alerta>No se pudieron cargar los reportes. Inténtalo más tarde.</Alerta>
      </section>
    );
  }
  if (!opciones) return <PantallaCarga mensaje="Cargando los reportes…" />;

  const iconos = ICONOS_TARJETAS[pestana];
  // "Ver historial" desde un plan, clínica o comunicado: la pestaña Actividad muestra solo los cambios de ese registro
  const historialDe =
    pestana === "actividad" && filtrosActividad.registro
      ? (datos?.registro ?? { identificador: filtrosActividad.registro, nombre: "", cambios: 0 })
      : null;

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Reportes</h1>
          <p className={estilos.subtitulo}>Analiza el rendimiento de tu gimnasio y descarga los reportes.</p>
        </div>
        <div className={estilos.controles}>
          {general && !SOLO_EMPRESA.includes(pestana) && (
            <label className={estilos.selectorSede}>
              <span className="solo-lectores">Sede</span>
              <Selector
                etiqueta="Sede"
                valor={sede}
                vacio="Todas las sedes"
                opciones={sedes.map((opcion) => ({ valor: opcion.identificador, texto: opcion.nombre }))}
                onCambiar={(nueva) => {
                  setSede(nueva);
                  setPagina(1);
                }}
              />
            </label>
          )}
          <SelectorRango
            opciones={opciones.rangos}
            valor={rango}
            onCambiar={(nuevo) => {
              setRango(nuevo);
              setPagina(1);
            }}
          />
        </div>
      </header>

      <nav className={`${estilos.pestanas} anim-entrar-arriba`} role="tablist" aria-label="Reportes">
        {opciones.tipos.map(({ valor, texto }) => {
          const IconoPestana = ICONOS_PESTANA[valor];
          return (
            <button
              key={valor}
              type="button"
              role="tab"
              aria-selected={pestana === valor}
              className={`${estilos.pestana} ${pestana === valor ? estilos.pestanaActiva : ""}`}
              onClick={() => cambiarPestana(valor)}
            >
              <IconoPestana tamano={18} />
              {texto}
            </button>
          );
        })}
      </nav>

      <div className={estilos.barra}>
        <p className={estilos.rango}>
          {datos ? datos.rango.texto : "—"}
          {SOLO_EMPRESA.includes(pestana) && <span> · Toda la empresa</span>}
        </p>
        <div className={estilos.descargas}>
          {opciones.formatos.map((formato) => {
            return (
              <button
                key={formato.valor}
                type="button"
                className={`${estilos.descargar} ${estilos[formato.valor]}`}
                disabled={descargando !== null || !datos}
                onClick={() => void descargar(formato.valor)}
                title={`Descargar en ${formato.texto}`}
              >
                {descargando === formato.valor ? (
                  <IconoDescargar tamano={16} />
                ) : (
                  <LogoArchivo tipo={formato.valor === "pdf" ? "pdf" : "excel"} tamano={20} />
                )}
                {descargando === formato.valor ? "Generando…" : formato.texto}
              </button>
            );
          })}
        </div>
      </div>

      {pestana === "actividad" && (
        <FiltrosActividad
          modulos={opciones.modulos}
          responsables={datos?.responsables ?? []}
          aplicados={filtrosActividad}
          nombreRegistro={datos?.registro?.nombre}
          onCambiar={(nuevos) => {
            setFiltrosActividad(nuevos);
            setPagina(1);
          }}
        />
      )}

      {pestana === "asistencias" && (
        <FiltrosAsistencias
          aplicados={filtros}
          onAplicar={(nuevos) => {
            setFiltros(nuevos);
            setPagina(1);
          }}
        />
      )}

      {errorDatos ? (
        <Alerta>
          {mensajeParaMostrar(errorDatos)}{" "}
          <button type="button" className={estilos.reintentar} onClick={() => setReintento((valor) => valor + 1)}>
            Reintentar
          </button>
        </Alerta>
      ) : !datos ? (
        <p className={estilos.cargando}>Cargando el reporte…</p>
      ) : historialDe ? (
        // Historial de un registro (desde "Ver historial"): sus cambios en el panel y lo que vivió (atenciones, ventas,
        // publicación), sin totales de la empresa
        <div className={`${estilos.contenido} ${cargando ? estilos.actualizando : ""}`}>
          {datos.tabla && (
            <Bloque titulo={`Movimientos de ${historialDe.nombre || "este registro"}`} retraso={120}>
              <TablaReporte
                tabla={datos.tabla}
                porPagina={porPagina}
                tamanos={TAMANOS}
                vacio={`Aún no hay movimientos de ${historialDe.nombre || "este registro"}.`}
                onCambiarPagina={setPagina}
                onCambiarPorPagina={(tamano) => {
                  setPorPagina(tamano);
                  setPagina(1);
                }}
              />
            </Bloque>
          )}
        </div>
      ) : (
        <div className={`${estilos.contenido} ${cargando ? estilos.actualizando : ""}`}>
          <div className={estilos.tarjetas}>
            {datos.tarjetas.map((tarjeta, i) => (
              <TarjetaIndicador
                key={`${pestana}-${tarjeta.etiqueta}`}
                titulo={tarjeta.etiqueta}
                Icono={iconos[i] ?? IconoReportes}
                valor={tarjeta.valor}
                textoValor={tarjeta.texto}
                variacion={tarjeta.variacion}
                comparacion="vs. periodo anterior"
                detalle={tarjeta.detalle || undefined}
                vacio="Sin datos."
                retraso={40 + i * 50}
              />
            ))}
          </div>

          {pestana === "resumen" && <Resumen datos={datos} />}
          {pestana === "socios" && (
            <div className={estilos.mitades}>
              <Bloque titulo="Socios activos hoy por plan" retraso={200}>
                <Barras
                  serie="Socios"
                  filas={(datos.por_plan ?? []).map((f) => ({ nombre: "plan" in f ? f.plan : f.nombre, total: "total" in f ? f.total : 0 }))}
                />
              </Bloque>
              <Bloque titulo="Estado de membresías hoy" retraso={240}>
                <Barras serie="Socios" filas={(datos.estado_membresias ?? []).map((f) => ({ nombre: f.estado, total: f.total }))} />
              </Bloque>
            </div>
          )}
          {pestana === "ventas" && <Ventas datos={datos} />}
          {pestana === "asistencias" && (
            <Asistencias
              datos={datos}
              porPagina={porPagina}
              onCambiarPagina={setPagina}
              onCambiarPorPagina={(tamano) => {
                setPorPagina(tamano);
                setPagina(1);
              }}
            />
          )}
          {pestana === "actividad" && (
            <div className={estilos.mitades}>
              <Bloque titulo="Acciones por módulo" retraso={200}>
                <Barras serie="Acciones" filas={datos.por_modulo ?? []} />
              </Bloque>
              <Bloque titulo="Acciones por persona" retraso={240}>
                <Barras serie="Acciones" filas={datos.por_persona ?? []} />
              </Bloque>
            </div>
          )}
          {pestana === "personal" && (
            <div className={estilos.mitades}>
              <Bloque titulo="Cuentas por rol" retraso={200}>
                <Barras serie="Cuentas" filas={datos.por_rol ?? []} />
              </Bloque>
              <Bloque titulo="Cuentas por estado" retraso={240}>
                <Barras serie="Cuentas" filas={datos.por_estado ?? []} />
              </Bloque>
            </div>
          )}
          {pestana === "instalaciones" && (
            <div className={estilos.mitades}>
              <Bloque titulo="Máquinas por sede" retraso={200}>
                <GraficaBarras
                  etiquetas={(datos.maquinas_por_sede ?? []).map((f) => f.sede)}
                  series={[
                    { nombre: "Operativas", valores: (datos.maquinas_por_sede ?? []).map((f) => f.operativas), color: AMARILLO },
                    {
                      nombre: "En mantenimiento",
                      valores: (datos.maquinas_por_sede ?? []).map((f) => f.mantenimiento),
                      color: "#f5a524",
                    },
                    {
                      nombre: "Fuera de servicio",
                      valores: (datos.maquinas_por_sede ?? []).map((f) => f.fuera_servicio),
                      color: "#ff6b6b",
                    },
                  ]}
                  vacio="Aún no hay máquinas registradas."
                />
              </Bloque>
              <Bloque titulo="Socios activos por sede" retraso={240}>
                <Barras serie="Socios activos" filas={datos.socios_por_sede ?? []} vacio="Aún no hay socios activos." />
              </Bloque>
            </div>
          )}

          {datos.tabla && (
            <Bloque titulo={datos.tabla.titulo} retraso={260}>
              <TablaReporte
                tabla={datos.tabla}
                porPagina={porPagina}
                tamanos={TAMANOS}
                onCambiarPagina={setPagina}
                onCambiarPorPagina={(tamano) => {
                  setPorPagina(tamano);
                  setPagina(1);
                }}
              />
            </Bloque>
          )}
          {datos.tablas?.map((tabla, i) => (
            <Bloque key={tabla.titulo} titulo={tabla.titulo} retraso={260 + i * 60}>
              <TablaReporte tabla={tabla} vacio="Sin registros." />
            </Bloque>
          ))}
        </div>
      )}

      <ReportesRecientes version={versionRecientes} onDescargar={(reporte) => void bajar(reporte)} retraso={320} />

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

interface PropsBarras {
  filas: readonly { nombre: string; total: number }[];
  /** Qué se cuenta: es el texto del globo ("Acciones: 3", "Socios: 12"). */
  serie: string;
  vacio?: string;
}

/** Barras simples de conteos (planes, módulos, roles, estados). */
function Barras({ filas, serie, vacio = "Sin datos en este rango." }: PropsBarras) {
  return (
    <GraficaBarras
      etiquetas={filas.map((fila) => fila.nombre)}
      series={[{ nombre: serie, valores: filas.map((fila) => fila.total), color: AMARILLO }]}
      vacio={vacio}
    />
  );
}

function Resumen({ datos }: { datos: DatosReporte }) {
  const evolucion = datos.evolucion;
  const series = [
    { nombre: "Socios nuevos", valores: evolucion?.socios_nuevos ?? [], tono: "primario" as const },
    { nombre: "Membresías vendidas", valores: evolucion?.membresias ?? [], tono: "gris" as const },
  ];
  const planes = datos.planes ?? [];
  const porSede = (datos.por_sede ?? []) as { sede: string; total: number }[];
  return (
    <>
      <div className={estilos.dosTercios}>
        <Bloque titulo="Evolución" retraso={200} accion={<LeyendaSeries series={series} />}>
          <GraficaLineas etiquetas={evolucion?.etiquetas ?? []} series={series} vacio="Sin movimientos en este rango." />
        </Bloque>
        <Bloque titulo="Distribución de planes" retraso={240}>
          <GraficaDona
            segmentos={planes.map((plan, i) => ({ etiqueta: plan.plan, valor: plan.total, color: COLORES_DONA[i] }))}
            etiquetaCentro={planes[0]?.plan ?? ""}
            vacio={planes.length ? undefined : "Sin ventas en este rango."}
          />
        </Bloque>
      </div>
      <div className={estilos.mitades}>
        <Bloque titulo="Socios activos por sede" retraso={280}>
          <Barras serie="Socios activos" filas={porSede.map((fila) => ({ nombre: fila.sede, total: fila.total }))} />
        </Bloque>
        <Bloque titulo="Estado de membresías hoy" retraso={320}>
          <Barras serie="Socios" filas={(datos.estado_membresias ?? []).map((fila) => ({ nombre: fila.estado, total: fila.total }))} />
        </Bloque>
      </div>
    </>
  );
}

function Ventas({ datos }: { datos: DatosReporte }) {
  const series = [{ nombre: "Ingresos (S/)", valores: datos.ingresos?.valores ?? [], tono: "primario" as const }];
  const tabla = (titulo: string, filas: Agrupado[]) => ({
    titulo,
    columnas: [
      { titulo: "Nombre", tipo: "texto" as const },
      { titulo: "Membresías", tipo: "numero" as const },
      { titulo: "Ingresos", tipo: "soles" as const },
    ],
    filas: filas.map((fila) => [fila.nombre, String(fila.cantidad), fila.ingresos_texto]),
    total: filas.length,
  });
  return (
    <>
      <Bloque titulo="Ingresos" retraso={200} accion={<LeyendaSeries series={series} />}>
        <GraficaLineas etiquetas={datos.ingresos?.etiquetas ?? []} series={series} vacio="Sin ventas en este rango." />
      </Bloque>
      <div className={estilos.mitades}>
        <Bloque titulo="Por plan" retraso={240}>
          <TablaReporte tabla={tabla("Por plan", lista(datos.por_plan))} vacio="Sin ventas en este rango." />
        </Bloque>
        <Bloque titulo="Por sede" retraso={280}>
          <TablaReporte tabla={tabla("Por sede", lista(datos.por_sede))} vacio="Sin ventas en este rango." />
        </Bloque>
      </div>
    </>
  );
}

interface PropsAsistencias {
  datos: DatosReporte;
  porPagina: number;
  onCambiarPagina: (pagina: number) => void;
  onCambiarPorPagina: (porPagina: number) => void;
}

function Asistencias({ datos, porPagina, onCambiarPagina, onCambiarPorPagina }: PropsAsistencias) {
  const evolucion = datos.evolucion_asistencias;
  const series = [
    { nombre: "Asistencias", valores: evolucion?.asistencias ?? [], tono: "primario" as const },
    { nombre: "Socios", valores: evolucion?.socios ?? [], tono: "gris" as const },
  ];
  const planes = datos.asistencias_por_plan ?? [];
  const vacio = "Sin asistencias en este rango.";
  return (
    <>
      <div className={estilos.dosTercios}>
        <Bloque titulo="Evolución de asistencias" retraso={200} accion={<LeyendaSeries series={series} />}>
          <GraficaLineas etiquetas={evolucion?.etiquetas ?? []} series={series} vacio={vacio} />
        </Bloque>
        <Bloque titulo="Asistencias por plan" retraso={240}>
          <GraficaDona
            segmentos={planes.map((plan, i) => ({ etiqueta: plan.plan, valor: plan.total, color: COLORES_DONA[i] }))}
            etiquetaCentro={planes[0]?.plan ?? ""}
            vacio={planes.length ? undefined : vacio}
          />
        </Bloque>
      </div>
      <div className={estilos.mitades}>
        <Bloque titulo="Asistencias por día de la semana" retraso={280}>
          <Barras serie="Asistencias" filas={datos.por_dia_semana ?? []} vacio={vacio} />
        </Bloque>
        <Bloque titulo="Mapa por horario" retraso={320}>
          {datos.mapa_horario && <MapaHorario mapa={datos.mapa_horario} vacio={vacio} />}
        </Bloque>
      </div>
      {datos.asistencias_por_sede && (
        <Bloque titulo="Asistencias por sede" retraso={340}>
          <Barras serie="Asistencias" filas={datos.asistencias_por_sede} vacio={vacio} />
        </Bloque>
      )}
      {datos.detalle_asistencias && (
        <Bloque titulo="Detalle por socio" retraso={360}>
          <TablaAsistencias
            detalle={datos.detalle_asistencias}
            porPagina={porPagina}
            tamanos={TAMANOS}
            onCambiarPagina={onCambiarPagina}
            onCambiarPorPagina={onCambiarPorPagina}
          />
        </Bloque>
      )}
    </>
  );
}
