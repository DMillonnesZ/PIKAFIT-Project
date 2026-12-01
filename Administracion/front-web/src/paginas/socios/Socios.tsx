import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { DetalleSocio } from "@/componentes/socios/DetalleSocio";
import { FiltrosSocios } from "@/componentes/socios/FiltrosSocios";
import { FormularioSocio, type PropuestaRenovacion } from "@/componentes/socios/FormularioSocio";
import { PiePaginacion } from "@/componentes/ui/PiePaginacion";
import { RenovarMembresia } from "@/componentes/socios/RenovarMembresia";
import { TablaSocios } from "@/componentes/socios/TablaSocios";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import { IconoBillete, IconoCalendarioCheck, IconoMas, IconoUsuarioMas, IconoUsuarios } from "@/componentes/ui/Iconos";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { FILTROS_VACIOS, intervaloRefresco, OPCIONES_ESTADO, TAMANOS_PAGINA } from "@/constantes/socios";
import { useRefresco } from "@/hooks/useRefresco";
import { useSesion } from "@/hooks/useSesion";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { planesServicio } from "@/servicios/planesServicio";
import { sedesServicio } from "@/servicios/sedesServicio";
import { sociosServicio } from "@/servicios/sociosServicio";
import type { Plan } from "@/tipos/planes";
import type { Sede } from "@/tipos/sedes";
import type {
  DetalleSocio as Detalle,
  FiltrosSocios as Filtros,
  PaginaSocios,
  Socio,
  TarjetasSocios,
} from "@/tipos/socios";
import { esGeneral, sedeDe } from "@/utils/alcance";
import { unaSola } from "@/utils/filtros";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Socios.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

/** Ventana abierta. desdeDetalle: al terminar se vuelve al detalle del socio. */
type Ventana =
  | { tipo: "alta" }
  | { tipo: "detalle"; identificador: string }
  | { tipo: "edicion"; socio: Socio; desdeDetalle: boolean }
  | { tipo: "renovar"; identificador: string; propuesta?: PropuestaRenovacion; desdeDetalle: boolean }
  | { tipo: "estado"; socio: Socio; desdeDetalle: boolean };

/** Filtros iniciales desde la URL (Inicio: ?estado=por_vencer · Planes: ?plan=<identificador> · ?asistencia=sin_asistir). */
function filtrosDeUrl(parametros: URLSearchParams): Filtros {
  const estado = parametros.get("estado") ?? "";
  const valido = OPCIONES_ESTADO.some((opcion) => opcion.valor === estado);
  return {
    ...FILTROS_VACIOS,
    estado: valido ? estado : "",
    plan: parametros.get("plan") ?? "",
    asistencia: parametros.get("asistencia") === "sin_asistir" ? "sin_asistir" : "",
  };
}

/** Ventana inicial desde la URL: ?nuevo abre el alta y ?socio=<identificador> su detalle. */
function ventanaDeUrl(parametros: URLSearchParams): Ventana | null {
  const socio = parametros.get("socio");
  if (socio) return { tipo: "detalle", identificador: socio };
  return parametros.has("nuevo") ? { tipo: "alta" } : null;
}

/**
 * Socios del gimnasio (HU-057): tarjetas de resumen, filtros, tabla paginada, alta con membresía, edición,
 * renovación y estado de la cuenta. El back filtra, pagina, calcula los estados y los números y valida cada cambio;
 * la administración general ve todas las sedes y un administrador de sede, solo la suya.
 */
export function Socios() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const [parametros, setParametros] = useSearchParams();
  const [filtros, setFiltros] = useState<Filtros>(() => filtrosDeUrl(parametros));
  const [pagina, setPagina] = useState(1);
  const [porPagina, setPorPagina] = useState<number>(TAMANOS_PAGINA[0]);
  const [version, setVersion] = useState(0); // sube tras cada cambio: recarga tabla y tarjetas
  const [versionDetalle, setVersionDetalle] = useState(0);
  const [planes, setPlanes] = useState<Plan[] | null>(null);
  const [sedes, setSedes] = useState<Sede[] | null>(null);
  const [errorCatalogos, setErrorCatalogos] = useState<ErrorApi | null>(null);
  const [intentoCatalogos, setIntentoCatalogos] = useState(0);
  const [lista, setLista] = useState<PaginaSocios | null>(null);
  // Consulta (filtros, página y versión) de la que ya llegó respuesta: si no es la actual, la tabla está cargando
  const [consultaRespondida, setConsultaRespondida] = useState("");
  const [errorLista, setErrorLista] = useState<ErrorApi | null>(null);
  const [tarjetas, setTarjetas] = useState<TarjetasSocios | null>(null);
  const [ventana, setVentana] = useState<Ventana | null>(() => ventanaDeUrl(parametros));
  const [procesando, setProcesando] = useState(false);
  const [enviandoCodigo, setEnviandoCodigo] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  // Los parámetros de la URL solo sirven para entrar: se limpian para que recargar no vuelva a abrir nada
  useEffect(() => {
    if (parametros.size) setParametros({}, { replace: true });
  }, [parametros, setParametros]);

  // Planes (filtro y formularios) y, para la administración general, sedes
  useEffect(() => {
    const control = new AbortController();
    Promise.all([
      planesServicio.listar({}, { signal: control.signal }),
      general ? sedesServicio.listar({ signal: control.signal }) : Promise.resolve(null),
    ])
      .then(([listaPlanes, listaSedes]) => {
        setPlanes(listaPlanes);
        setSedes(listaSedes);
        setErrorCatalogos(null);
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorCatalogos(ErrorApi.desde(error));
      });
    return () => control.abort();
  }, [general, intentoCatalogos]);

  // Tabla y tarjetas al día sin recargar: al volver a la pestaña y, mientras haya códigos por salir o cuentas sin
  // activar, cada pocos segundos (sin mostrar «cargando»: la consulta no cambia)
  const refresco = useRefresco(intervaloRefresco(lista?.resultados.map((socio) => socio.cuenta_app?.estado) ?? []));

  // Página de la tabla
  const consulta = JSON.stringify([filtros, pagina, porPagina, version]);
  const cargandoLista = consulta !== consultaRespondida;
  useEffect(() => {
    const control = new AbortController();
    const actual = JSON.stringify([filtros, pagina, porPagina, version]);
    sociosServicio
      .listar(filtros, pagina, porPagina, { signal: control.signal })
      .then((datos) => {
        setLista(datos);
        setErrorLista(null);
        setConsultaRespondida(actual);
      })
      .catch((error: unknown) => {
        if (esCancelacion(error)) return;
        setErrorLista(ErrorApi.desde(error));
        setConsultaRespondida(actual);
      });
    return () => control.abort();
  }, [filtros, pagina, porPagina, version, refresco]);

  // Tarjetas (de la sede filtrada, si la administración general eligió una)
  useEffect(() => {
    const control = new AbortController();
    sociosServicio
      .resumen(unaSola(filtros.sede), { signal: control.signal })
      .then(setTarjetas)
      .catch(() => setTarjetas(null)); // sin tarjetas la tabla sigue funcionando
    return () => control.abort();
  }, [filtros.sede, version, refresco]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  /** Tras un cambio: recarga tabla y tarjetas y, si se venía del detalle, vuelve a él actualizado. */
  function despuesDeCambiar(socio: Detalle, desdeDetalle: boolean) {
    setVersion((valor) => valor + 1);
    setVersionDetalle((valor) => valor + 1);
    setVentana(desdeDetalle ? { tipo: "detalle", identificador: socio.identificador } : null);
  }

  function cerrar(desdeDetalle: boolean, identificador: string) {
    setVentana(desdeDetalle ? { tipo: "detalle", identificador } : null);
  }

  async function cambiarEstado(socio: Socio, desdeDetalle: boolean) {
    setProcesando(true);
    try {
      const actualizado = await sociosServicio.cambiarEstado(socio.identificador, !socio.activo);
      despuesDeCambiar(actualizado, desdeDetalle);
      // Si aún no activaba su cuenta, el back le envió un código nuevo al reactivarla
      const conCodigo = actualizado.activo && actualizado.cuenta_app?.estado === "enviando";
      avisar(
        "exito",
        actualizado.activo ? "Cuenta reactivada" : "Cuenta desactivada",
        !actualizado.activo
          ? `${socio.nombre_completo} ya no puede entrar a PikaFit. Su historial se conserva.`
          : conCodigo
            ? `Le enviamos a ${actualizado.correo} un código nuevo para que active su cuenta.`
            : `${socio.nombre_completo} puede volver a entrar a PikaFit con su correo y su contraseña.`,
      );
    } catch (error) {
      cerrar(desdeDetalle, socio.identificador);
      avisar("error", "No se pudo cambiar el estado", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(false);
    }
  }

  async function enviarCodigo(socio: Socio, desdeDetalle: boolean) {
    setEnviandoCodigo(true);
    try {
      const actualizado = await sociosServicio.reenviarCodigo(socio.identificador);
      despuesDeCambiar(actualizado, desdeDetalle);
      avisar(
        "exito",
        "Código enviado",
        `Le enviamos a ${actualizado.correo} un código para que active su cuenta.`,
      );
    } catch (error) {
      avisar("error", "No se pudo enviar el código", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setEnviandoCodigo(false);
    }
  }

  if (errorCatalogos) {
    return (
      <ErrorDeCarga
        error={errorCatalogos}
        onReintentar={() => {
          setErrorCatalogos(null);
          setIntentoCatalogos((intento) => intento + 1);
        }}
      />
    );
  }
  if (!planes) return <PantallaCarga mensaje="Cargando los socios…" />;

  const planesActivos = planes.filter((plan) => plan.activo);
  const sedesActivas = sedes ? sedes.filter((sede) => sede.activa) : null;
  const hayFiltros = Object.values(filtros).some(Boolean);
  const ingresos = tarjetas?.ingresos_mes;

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Socios</h1>
          <p className={estilos.subtitulo}>
            {general
              ? "Gestiona la información de tus socios."
              : `Socios de ${sedeDe(administrador)?.nombre ?? "tu sede"}.`}
          </p>
        </div>
        <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
          Nuevo socio
        </Boton>
      </header>

      <div className={estilos.tarjetas}>
        <TarjetaIndicador
          titulo="Socios totales"
          Icono={IconoUsuarios}
          valor={tarjetas?.socios_totales.total ?? null}
          variacion={tarjetas?.socios_totales.variacion}
          serie={tarjetas?.socios_totales.serie}
          vacio="No se pudo cargar."
          retraso={60}
        />
        <TarjetaIndicador
          titulo="Nuevos este mes"
          Icono={IconoUsuarioMas}
          valor={tarjetas?.nuevos_mes.total ?? null}
          variacion={tarjetas?.nuevos_mes.variacion}
          personas={tarjetas && {
            total: tarjetas.nuevos_mes.total,
            lista: tarjetas.nuevos_mes.personas,
            etiqueta: "Nuevos este mes",
          }}
          vacio="No se pudo cargar."
          retraso={120}
        />
        <TarjetaIndicador
          titulo="Activos"
          Icono={IconoCalendarioCheck}
          valor={tarjetas?.activos.total ?? null}
          detalle={tarjetas ? `${tarjetas.activos.porcentaje}% de los socios` : undefined}
          serie={tarjetas?.activos.serie}
          vacio="No se pudo cargar."
          retraso={180}
        />
        <TarjetaIndicador
          titulo="Ingresos del mes"
          Icono={IconoBillete}
          valor={ingresos ? Number(ingresos.total) : null}
          textoValor={ingresos?.total_texto}
          variacion={ingresos?.variacion}
          serie={ingresos?.serie}
          vacio="No se pudo cargar."
          retraso={240}
        />
      </div>

      <FiltrosSocios
        aplicados={filtros}
        planes={planes}
        sedes={sedes}
        onAplicar={(nuevos) => {
          setFiltros(nuevos);
          setPagina(1);
        }}
      />

      <div className={`${estilos.tabla} anim-entrar-arriba`}>
        {errorLista ? (
          <Alerta>
            {mensajeParaMostrar(errorLista)}{" "}
            <button type="button" className={estilos.reintentar} onClick={() => setVersion((valor) => valor + 1)}>
              Reintentar
            </button>
          </Alerta>
        ) : (
          <TablaSocios
            socios={lista?.resultados ?? []}
            conSede={general}
            cargando={cargandoLista}
            vacio={
              hayFiltros
                ? "Ningún socio coincide con los filtros."
                : "Aún no hay socios. Registra el primero con «Nuevo socio»."
            }
            onVer={(socio) => setVentana({ tipo: "detalle", identificador: socio.identificador })}
            onEditar={(socio) => setVentana({ tipo: "edicion", socio, desdeDetalle: false })}
            onRenovar={(socio) =>
              setVentana({ tipo: "renovar", identificador: socio.identificador, desdeDetalle: false })
            }
            onCambiarEstado={(socio) => setVentana({ tipo: "estado", socio, desdeDetalle: false })}
            onEnviarCodigo={(socio) => void enviarCodigo(socio, false)}
          />
        )}
        {lista && !errorLista && (
          <PiePaginacion
            pagina={lista.pagina}
            paginas={lista.paginas}
            total={lista.total}
            desde={lista.desde}
            hasta={lista.hasta}
            porPagina={porPagina}
            tamanos={TAMANOS_PAGINA}
            singular="socio"
            plural="socios"
            onCambiarPagina={setPagina}
            onCambiarPorPagina={(tamano) => {
              setPorPagina(tamano);
              setPagina(1);
            }}
          />
        )}
      </div>

      {ventana?.tipo === "detalle" && (
        <DetalleSocio
          identificador={ventana.identificador}
          version={versionDetalle}
          onCerrar={() => setVentana(null)}
          onEditar={(socio) => setVentana({ tipo: "edicion", socio, desdeDetalle: true })}
          onRenovar={(socio) => setVentana({ tipo: "renovar", identificador: socio.identificador, desdeDetalle: true })}
          onCambiarEstado={(socio) => setVentana({ tipo: "estado", socio, desdeDetalle: true })}
          onEnviarCodigo={(socio) => void enviarCodigo(socio, true)}
          enviandoCodigo={enviandoCodigo}
          onCuentaCambiada={() => setVersion((valor) => valor + 1)}
        />
      )}

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && (
        <FormularioSocio
          socio={ventana.tipo === "edicion" ? ventana.socio : undefined}
          planes={planesActivos}
          sedes={sedesActivas}
          sedePropia={sedeDe(administrador)?.nombre}
          onCerrar={() =>
            ventana.tipo === "edicion" ? cerrar(ventana.desdeDetalle, ventana.socio.identificador) : setVentana(null)
          }
          onRenovar={(identificador, propuesta) =>
            setVentana({ tipo: "renovar", identificador, propuesta, desdeDetalle: false })
          }
          onGuardado={(socio, creado) => {
            despuesDeCambiar(socio, ventana.tipo === "edicion" && ventana.desdeDetalle);
            avisar(
              "exito",
              creado ? "Socio registrado" : "Cambios guardados",
              creado
                ? `Le enviamos a ${socio.correo} un código para que active su cuenta y cree su contraseña.`
                : socio.cuenta_app?.estado === "enviando"
                  ? `Le enviamos a ${socio.correo} un código nuevo para que active su cuenta.`
                  : `Se actualizaron los datos de ${socio.nombre_completo}.`,
            );
          }}
        />
      )}

      {ventana?.tipo === "renovar" && (
        <RenovarMembresia
          identificador={ventana.identificador}
          planes={planesActivos}
          propuesta={ventana.propuesta}
          onCerrar={() => cerrar(ventana.desdeDetalle, ventana.identificador)}
          onRenovado={(socio) => {
            despuesDeCambiar(socio, ventana.desdeDetalle);
            avisar("exito", "Membresía renovada", `${socio.nombre_completo} · ${socio.estado_detalle}`);
          }}
        />
      )}

      {ventana?.tipo === "estado" && (
        <Dialogo
          titulo={ventana.socio.activo ? "¿Desactivar la cuenta?" : "¿Reactivar la cuenta?"}
          bloqueado={procesando}
          onCerrar={() => cerrar(ventana.desdeDetalle, ventana.socio.identificador)}
        >
          <p className={estilos.texto}>
            {ventana.socio.activo ? (
              <>
                <strong>{ventana.socio.nombre_completo}</strong> no podrá entrar a PikaFit. Su membresía y su historial
                se conservan, y puedes reactivarla cuando quieras.
              </>
            ) : (
              <>
                <strong>{ventana.socio.nombre_completo}</strong>{" "}
                {!ventana.socio.cuenta_app || ventana.socio.cuenta_app.estado === "activa"
                  ? "podrá volver a entrar a PikaFit con su correo y su contraseña."
                  : "aún no activa su cuenta: le enviaremos a su correo un código nuevo para que la active."}
              </>
            )}
          </p>
          <div className={estilos.accionesDialogo}>
            <Boton
              variante="discreto"
              onClick={() => cerrar(ventana.desdeDetalle, ventana.socio.identificador)}
              deshabilitado={procesando}
            >
              Cancelar
            </Boton>
            <Boton
              variante={ventana.socio.activo ? "peligro" : "primario"}
              tamano="compacto"
              cargando={procesando}
              onClick={() => void cambiarEstado(ventana.socio, ventana.desdeDetalle)}
            >
              {ventana.socio.activo ? "Desactivar" : "Reactivar"}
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
