import { useEffect, useState, type ComponentType, type CSSProperties } from "react";
import { useSearchParams } from "react-router-dom";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { CatalogoMaquinas } from "@/componentes/maquinas/CatalogoMaquinas";
import { DetalleMaquina } from "@/componentes/maquinas/DetalleMaquina";
import { descargarQr } from "@/componentes/maquinas/descargarQr";
import { FormularioMaquina } from "@/componentes/maquinas/FormularioMaquina";
import { TarjetaMaquina } from "@/componentes/maquinas/TarjetaMaquina";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import {
  IconoBuscar,
  IconoCheck,
  IconoEtiqueta,
  IconoHerramienta,
  IconoMas,
  IconoPesa,
  IconoProhibido,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import type { AccionMenu } from "@/componentes/ui/MenuAcciones";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { FILTROS_VACIOS, TAMANOS_PAGINA } from "@/constantes/maquinas";
import { useSesion } from "@/hooks/useSesion";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { maquinasServicio } from "@/servicios/maquinasServicio";
import { sedesServicio } from "@/servicios/sedesServicio";
import type { EstadoMaquina, FiltrosMaquinas, Maquina, PaginaMaquinas, ResumenMaquinas } from "@/tipos/maquinas";
import type { Sede } from "@/tipos/sedes";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Maquinas.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; maquina: Maquina }
  | { tipo: "detalle"; maquina: Maquina }
  | { tipo: "eliminar"; maquina: Maquina }
  | { tipo: "catalogo" };

const ESPERA_BUSQUEDA_MS = 300;

/** Tarjetas de estado: su icono y la acción del menú ⋯ que lleva a ese estado. */
const ESTADOS: Record<EstadoMaquina, { Icono: ComponentType<PropsIcono>; accion: string; aviso: string }> = {
  operativa: { Icono: IconoCheck, accion: "Marcar como operativa", aviso: "vuelve a estar disponible para los socios." },
  mantenimiento: {
    Icono: IconoHerramienta,
    accion: "Enviar a mantenimiento",
    aviso: "pasó a mantenimiento: no se ofrece a los socios.",
  },
  fuera_servicio: {
    Icono: IconoProhibido,
    accion: "Marcar fuera de servicio",
    aviso: "quedó fuera de servicio: no se ofrece a los socios.",
  },
};

/**
 * Inventario de máquinas (HU-015): tarjetas por estado, filtros y la grilla paginada. Cada sede registra y ve
 * solo sus máquinas; la administración general ve las de todas y elige la sede al registrar. El back aplica el
 * alcance, valida, crea el QR y calcula los números; aquí solo se muestran.
 */
export function Maquinas() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const [parametros, setParametros] = useSearchParams();
  const [lista, setLista] = useState<PaginaMaquinas | null>(null);
  const [errorLista, setErrorLista] = useState<ErrorApi | null>(null);
  const [resumen, setResumen] = useState<ResumenMaquinas | null>(null);
  const [sedes, setSedes] = useState<Sede[] | null>(null);
  const [version, setVersion] = useState(0); // sube tras cada cambio: recarga grilla, tarjetas y detalle
  const [filtros, setFiltros] = useState<FiltrosMaquinas>(FILTROS_VACIOS);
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

  // La búsqueda se manda al back cuando se deja de escribir
  useEffect(() => {
    const texto = busqueda.trim();
    const espera = window.setTimeout(() => {
      setFiltros((actuales) => (actuales.busqueda === texto ? actuales : { ...actuales, busqueda: texto }));
      setPagina(1);
    }, ESPERA_BUSQUEDA_MS);
    return () => window.clearTimeout(espera);
  }, [busqueda]);

  // Sedes: la administración general filtra y elige la sede al registrar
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
    maquinasServicio
      .listar(filtros, pagina, porPagina, { signal: control.signal })
      .then((pagina) => {
        setLista(pagina);
        setErrorLista(null);
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorLista(ErrorApi.desde(error));
      });
    return () => control.abort();
  }, [filtros, pagina, porPagina, version]);

  // Tarjetas (de la sede filtrada, si la administración general eligió una)
  useEffect(() => {
    const control = new AbortController();
    maquinasServicio
      .resumen(filtros.sede, { signal: control.signal })
      .then(setResumen)
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setResumen(null); // sin tarjetas la grilla sigue funcionando
      });
    return () => control.abort();
  }, [filtros.sede, version]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  const recargar = () => setVersion((valor) => valor + 1);

  function filtrar(nuevos: Partial<FiltrosMaquinas>) {
    setFiltros((actuales) => ({ ...actuales, ...nuevos }));
    setPagina(1);
  }

  async function cambiarEstado(maquina: Maquina, estado: EstadoMaquina) {
    try {
      const actualizada = await maquinasServicio.cambiarEstado(maquina.identificador, estado);
      recargar();
      avisar("exito", actualizada.estado_texto, `${actualizada.nombre} ${ESTADOS[estado].aviso}`);
    } catch (error) {
      avisar("error", "No se pudo cambiar el estado", mensajeParaMostrar(ErrorApi.desde(error)));
    }
  }

  async function bajarQr(maquina: Maquina) {
    try {
      await descargarQr(maquina);
    } catch {
      avisar("error", "No se pudo descargar el QR", "Inténtalo de nuevo en unos segundos.");
    }
  }

  async function eliminar(maquina: Maquina) {
    setProcesando(true);
    try {
      await maquinasServicio.eliminar(maquina.identificador);
      recargar();
      avisar("exito", "Máquina eliminada", `${maquina.nombre} ya no está en el inventario.`);
    } catch (error) {
      avisar("error", "No se pudo eliminar la máquina", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  function accionesDe(maquina: Maquina): AccionMenu[] {
    const estados = (Object.keys(ESTADOS) as EstadoMaquina[]).filter((estado) => estado !== maquina.estado);
    return [
      ...estados.map((estado) => ({
        etiqueta: ESTADOS[estado].accion,
        onElegir: () => void cambiarEstado(maquina, estado),
      })),
      { etiqueta: "Descargar QR", onElegir: () => void bajarQr(maquina) },
      { etiqueta: "Eliminar máquina", peligro: true, onElegir: () => setVentana({ tipo: "eliminar", maquina }) },
    ];
  }

  if (!lista && !errorLista) return <PantallaCarga mensaje="Cargando las máquinas…" />;

  const hayFiltros =
    busqueda.trim() !== "" || filtros.sede !== "" || filtros.estado !== "" || filtros.categoria !== "";
  const inventarioVacio = resumen?.total === 0 && !filtros.sede;
  const sedesActivas = sedes ? sedes.filter((sede) => sede.activa) : null;
  const sedePropia = sedeDe(administrador)?.nombre;
  const total = resumen?.total ?? null;
  const porcentaje = (estado: EstadoMaquina) => resumen?.estados.find((item) => item.valor === estado);

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Máquinas</h1>
          <p className={estilos.subtitulo}>
            {general
              ? "Registra y gestiona las máquinas de todas las sedes."
              : `Registra y gestiona las máquinas de ${sedePropia ?? "tu sede"}.`}
          </p>
        </div>
        <div className={estilos.accionesCabecera}>
          {general && (
            <button type="button" className={estilos.catalogo} onClick={() => setVentana({ tipo: "catalogo" })}>
              <IconoEtiqueta tamano={16} />
              Categorías y grupos
            </button>
          )}
          <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
            Nueva máquina
          </Boton>
        </div>
      </header>

      <div className={estilos.tarjetas}>
        <TarjetaIndicador
          titulo="Total de máquinas"
          Icono={IconoPesa}
          valor={total}
          detalle={resumen?.alcance}
          vacio="No se pudo cargar."
          retraso={60}
        />
        {(["operativa", "mantenimiento", "fuera_servicio"] as const).map((estado, i) => {
          const datos = porcentaje(estado);
          return (
            <TarjetaIndicador
              key={estado}
              titulo={TITULOS[estado]}
              Icono={ESTADOS[estado].Icono}
              valor={datos?.total ?? null}
              detalle={datos ? `${formatearPorcentaje(datos.porcentaje)} del total` : undefined}
              vacio="No se pudo cargar."
              retraso={120 + i * 60}
            />
          );
        })}
      </div>

      {!inventarioVacio && (
        <div className={`${estilos.filtros} anim-entrar-arriba`} style={{ "--retraso": "280ms" } as CSSProperties}>
          <label className={estilos.buscador}>
            <IconoBuscar />
            <span className="solo-lectores">Buscar máquina</span>
            <input
              type="search"
              value={busqueda}
              onChange={(evento) => setBusqueda(evento.target.value)}
              placeholder="Buscar por nombre, código o marca…"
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
              onChange={(evento) => filtrar({ estado: evento.target.value as FiltrosMaquinas["estado"] })}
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
            <span className="solo-lectores">Categoría</span>
            <select
              value={filtros.categoria}
              onChange={(evento) => filtrar({ categoria: evento.target.value as FiltrosMaquinas["categoria"] })}
            >
              <option value="">Todas las categorías</option>
              {(resumen?.opciones.categorias ?? []).map((opcion) => (
                <option key={opcion.valor} value={opcion.valor}>
                  {opcion.texto}
                </option>
              ))}
            </select>
          </label>
          <button
            type="button"
            className={estilos.limpiar}
            disabled={!hayFiltros}
            onClick={() => {
              setBusqueda("");
              filtrar(FILTROS_VACIOS);
            }}
          >
            Limpiar filtros
          </button>
        </div>
      )}

      {errorLista ? (
        <Alerta>
          {mensajeParaMostrar(errorLista)}{" "}
          <button type="button" className={estilos.reintentar} onClick={recargar}>
            Reintentar
          </button>
        </Alerta>
      ) : inventarioVacio ? (
        <div className={`${estilos.vacio} anim-entrar-arriba`}>
          <span className={estilos.iconoVacio}>
            <IconoPesa tamano={32} />
          </span>
          <h2>Aún no hay máquinas</h2>
          <p>
            Registra la primera: se le genera un código QR y, mientras esté operativa, entra en las rutinas de los
            socios de su sede.
          </p>
          <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
            Registrar la primera máquina
          </Boton>
        </div>
      ) : (
        lista && (
          <>
            {lista.resultados.length === 0 ? (
              <p className={estilos.sinResultados}>Ninguna máquina coincide con los filtros.</p>
            ) : (
              <div className={estilos.grilla}>
                {lista.resultados.map((maquina, i) => (
                  <TarjetaMaquina
                    key={maquina.identificador}
                    maquina={maquina}
                    acciones={accionesDe(maquina)}
                    onVerDetalles={() => setVentana({ tipo: "detalle", maquina })}
                    onEditar={() => setVentana({ tipo: "edicion", maquina })}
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
              singular="máquina"
              plural="máquinas"
              onCambiarPagina={setPagina}
              onCambiarPorPagina={(tamano) => {
                setPorPagina(tamano);
                setPagina(1);
              }}
            />
          </>
        )
      )}

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && resumen && (!general || sedesActivas) && (
        <FormularioMaquina
          maquina={ventana.tipo === "edicion" ? ventana.maquina : undefined}
          opciones={resumen.opciones}
          sedes={general ? sedesActivas : null}
          sedePropia={sedePropia}
          puedeAgregarOpciones={general}
          onCerrar={() => setVentana(null)}
          onActualizado={recargar}
          onGuardado={(maquina, creada) => {
            setVentana(null);
            recargar();
            avisar(
              "exito",
              creada ? "Máquina registrada" : "Cambios guardados",
              `${maquina.nombre} · ${maquina.codigo_equipo}${creada ? " · su QR ya está listo" : ""}`,
            );
          }}
        />
      )}

      {ventana?.tipo === "catalogo" && <CatalogoMaquinas onCambiado={recargar} onCerrar={() => setVentana(null)} />}

      {ventana?.tipo === "detalle" && (
        <DetalleMaquina
          maquina={ventana.maquina}
          version={version}
          onEditar={(maquina) => setVentana({ tipo: "edicion", maquina })}
          onDescargarQr={(maquina) => void bajarQr(maquina)}
          onCerrar={() => setVentana(null)}
        />
      )}

      {ventana?.tipo === "eliminar" && (
        <Dialogo titulo="¿Eliminar esta máquina?" bloqueado={procesando} onCerrar={() => setVentana(null)}>
          <div className={estilos.advertencia}>
            <p>
              <strong>{ventana.maquina.nombre}</strong> ({ventana.maquina.codigo_equipo}) saldrá del inventario.
            </p>
            <ul>
              <li>Su QR deja de funcionar y ya no aparece en las rutinas.</li>
              <li>Si solo está en reparación, márcala en mantenimiento o fuera de servicio.</li>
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
              onClick={() => void eliminar(ventana.maquina)}
            >
              Eliminar máquina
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

const TITULOS: Record<EstadoMaquina, string> = {
  operativa: "Operativas",
  mantenimiento: "En mantenimiento",
  fuera_servicio: "Fuera de servicio",
};

/** 66.7 → "66.7%", 50 → "50%". */
function formatearPorcentaje(valor: number): string {
  return `${new Intl.NumberFormat("es-PE", { maximumFractionDigits: 1 }).format(valor)}%`;
}
