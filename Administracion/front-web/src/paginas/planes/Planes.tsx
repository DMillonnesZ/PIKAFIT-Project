import { useEffect, useState, type CSSProperties, type ReactNode } from "react";
import { useSearchParams } from "react-router-dom";
import { TarjetaIndicador } from "@/componentes/inicio/TarjetaIndicador";
import { FichaPlan } from "@/componentes/planes/FichaPlan";
import { FormularioPlan } from "@/componentes/planes/FormularioPlan";
import { TarjetaPlan } from "@/componentes/planes/TarjetaPlan";
import { Boton } from "@/componentes/ui/Boton";
import { Dialogo } from "@/componentes/ui/Dialogo";
import {
  IconoBuscar,
  IconoCalendarioCheck,
  IconoMas,
  IconoPlanes,
  IconoRenovar,
  IconoUsuarios,
} from "@/componentes/ui/Iconos";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { useMedia } from "@/hooks/useMedia";
import { useSesion } from "@/hooks/useSesion";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { planesServicio } from "@/servicios/planesServicio";
import type { DetallePlan, FiltrosPlanes, Plan, ResumenPlanes } from "@/tipos/planes";
import { esGeneral } from "@/utils/alcance";
import { codigoDe } from "@/utils/identificadores";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./Planes.module.css";

interface Aviso {
  id: number;
  tipo: "exito" | "error";
  titulo: string;
  mensaje: string;
}

type Ventana =
  | { tipo: "alta" }
  | { tipo: "edicion"; plan: DetallePlan }
  | { tipo: "desactivar"; plan: Plan }
  | { tipo: "eliminar"; plan: Plan };

const SIN_FILTROS: FiltrosPlanes = { busqueda: "", estado: "", tipo: "" };
const ESPERA_BUSQUEDA_MS = 300;

/**
 * Catálogo de planes (HU-057): tarjetas con los números de las suscripciones, filtros, la lista a la izquierda y el
 * detalle del plan a la derecha (en pantallas angostas, el detalle se abre como panel). Todo administrador del
 * gimnasio consulta (con los números de su alcance); solo la administración general crea y modifica. El back filtra,
 * calcula y valida.
 */
export function Planes() {
  const { administrador } = useSesion();
  const general = esGeneral(administrador);
  const ancha = useMedia("(min-width: 1180px)");
  const [parametros, setParametros] = useSearchParams();
  const [planes, setPlanes] = useState<Plan[] | null>(null);
  const [resumen, setResumen] = useState<ResumenPlanes | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [version, setVersion] = useState(0); // sube tras cada cambio: recarga lista, tarjetas y detalle
  const [filtros, setFiltros] = useState<FiltrosPlanes>(SIN_FILTROS);
  const [busqueda, setBusqueda] = useState("");
  const [elegido, setElegido] = useState<string | null>(() => parametros.get("plan"));
  const [ventana, setVentana] = useState<Ventana | null>(() =>
    general && parametros.has("nuevo") ? { tipo: "alta" } : null,
  );
  const [procesando, setProcesando] = useState(false);
  const [aviso, setAviso] = useState<Aviso | null>(null);

  // Los parámetros de la URL (?plan, ?nuevo) solo sirven para entrar: se limpian
  useEffect(() => {
    if (parametros.size) setParametros({}, { replace: true });
  }, [parametros, setParametros]);

  // La búsqueda se manda al back cuando se deja de escribir
  useEffect(() => {
    const texto = busqueda.trim();
    const espera = window.setTimeout(
      () => setFiltros((actuales) => (actuales.busqueda === texto ? actuales : { ...actuales, busqueda: texto })),
      ESPERA_BUSQUEDA_MS,
    );
    return () => window.clearTimeout(espera);
  }, [busqueda]);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .listar(filtros, { signal: control.signal })
      .then((lista) => {
        setPlanes(lista);
        setErrorCarga(null);
      })
      .catch((error: unknown) => {
        if (!esCancelacion(error)) setErrorCarga(ErrorApi.desde(error));
      });
    return () => control.abort();
  }, [filtros, version]);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .resumen({ signal: control.signal })
      .then(setResumen)
      .catch(() => setResumen(null)); // sin tarjetas la lista sigue funcionando
    return () => control.abort();
  }, [version]);

  function avisar(tipo: Aviso["tipo"], titulo: string, mensaje: string) {
    setAviso((anterior) => ({ id: (anterior?.id ?? 0) + 1, tipo, titulo, mensaje }));
  }

  const recargar = () => setVersion((valor) => valor + 1);

  async function cambiarEstado(plan: Plan, activo: boolean) {
    setProcesando(true);
    try {
      await planesServicio.cambiarEstado(plan.identificador, activo);
      recargar();
      avisar(
        "exito",
        activo ? "Plan activado" : "Plan desactivado",
        activo
          ? `${plan.nombre} vuelve a ofrecerse a los socios.`
          : `${plan.nombre} ya no se ofrece; las membresías vigentes siguen hasta su fin.`,
      );
    } catch (error) {
      avisar("error", "No se pudo cambiar el estado", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  async function eliminar(plan: Plan) {
    setProcesando(true);
    try {
      await planesServicio.eliminar(plan.identificador);
      setElegido(null);
      recargar();
      avisar("exito", "Plan eliminado", `${plan.nombre} ya no está en el catálogo.`);
    } catch (error) {
      avisar("error", "No se pudo eliminar el plan", mensajeParaMostrar(ErrorApi.desde(error)));
    } finally {
      setProcesando(false);
      setVentana(null);
    }
  }

  if (errorCarga) {
    return (
      <ErrorDeCarga
        error={errorCarga}
        onReintentar={() => {
          setErrorCarga(null);
          recargar();
        }}
      />
    );
  }
  if (!planes) return <PantallaCarga mensaje="Cargando los planes…" />;

  const hayFiltros = busqueda.trim() !== "" || filtros.estado !== "" || filtros.tipo !== "";
  const catalogoVacio = resumen?.total_planes === 0;
  // En pantalla ancha siempre hay uno elegido (el primero de la lista si no se eligió otro)
  const seleccion =
    planes.find((plan) => elegido !== null && codigoDe(plan.identificador) === codigoDe(elegido)) ??
    (ancha ? planes[0] : undefined);
  const tasa = resumen?.tasa_renovacion;

  const ficha = seleccion && (
    <FichaPlan
      key={seleccion.identificador}
      plan={seleccion}
      version={version}
      puedeGestionar={general}
      onEditar={(plan) => setVentana({ tipo: "edicion", plan })}
      onCambiarEstado={(plan) =>
        plan.activo ? setVentana({ tipo: "desactivar", plan }) : void cambiarEstado(plan, true)
      }
      onEliminar={(plan) => setVentana({ tipo: "eliminar", plan })}
    />
  );

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <div className={estilos.encabezado}>
          <h1 className={estilos.titulo}>Planes</h1>
          <p className={estilos.subtitulo}>
            {general
              ? "Crea y gestiona los planes de tu gimnasio: sus beneficios, precios y duración."
              : "Los planes del gimnasio y sus suscripciones en tu sede. Solo la administración general los modifica."}
          </p>
        </div>
        {general && (
          <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
            Nuevo plan
          </Boton>
        )}
      </header>

      <div className={estilos.tarjetas}>
        <TarjetaIndicador
          titulo="Total de planes"
          Icono={IconoPlanes}
          valor={resumen?.total_planes ?? null}
          detalle={resumen ? `${resumen.planes_activos} ${resumen.planes_activos === 1 ? "activo" : "activos"}` : ""}
          vacio="No se pudo cargar."
          retraso={60}
        />
        <TarjetaIndicador
          titulo="Suscripciones activas"
          Icono={IconoUsuarios}
          valor={resumen?.suscripciones_activas.total ?? null}
          variacion={resumen?.suscripciones_activas.variacion}
          vacio="No se pudo cargar."
          retraso={120}
        />
        <TarjetaIndicador
          titulo="Nuevas suscripciones (mes)"
          Icono={IconoCalendarioCheck}
          valor={resumen?.nuevas_mes.total ?? null}
          variacion={resumen?.nuevas_mes.variacion}
          vacio="No se pudo cargar."
          retraso={180}
        />
        <TarjetaIndicador
          titulo="Tasa de renovación"
          Icono={IconoRenovar}
          valor={tasa ? (tasa.porcentaje ?? 0) : null}
          textoValor={tasa ? (tasa.porcentaje === null ? "—" : `${tasa.porcentaje}%`) : undefined}
          detalle={textoTasa(tasa)}
          vacio="No se pudo cargar."
          retraso={240}
        />
      </div>

      {!catalogoVacio && (
        <div className={`${estilos.filtros} anim-entrar-arriba`} style={{ "--retraso": "280ms" } as CSSProperties}>
          <label className={estilos.buscador}>
            <IconoBuscar />
            <span className="solo-lectores">Buscar plan</span>
            <input
              type="search"
              value={busqueda}
              onChange={(evento) => setBusqueda(evento.target.value)}
              placeholder="Buscar plan por nombre o descripción…"
            />
          </label>
          <label className={estilos.selector}>
            <span className="solo-lectores">Estado</span>
            <select
              value={filtros.estado}
              onChange={(evento) => setFiltros({ ...filtros, estado: evento.target.value as FiltrosPlanes["estado"] })}
            >
              <option value="">Todos los estados</option>
              <option value="activo">Activos</option>
              <option value="inactivo">Inactivos</option>
            </select>
          </label>
          <label className={estilos.selector}>
            <span className="solo-lectores">Tipo de plan</span>
            <select value={filtros.tipo} onChange={(evento) => setFiltros({ ...filtros, tipo: evento.target.value })}>
              <option value="">Todos los tipos</option>
              {(resumen?.tipos ?? []).map((tipo) => (
                <option key={tipo.valor} value={tipo.valor}>
                  {tipo.texto}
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
              setFiltros(SIN_FILTROS);
            }}
          >
            Limpiar filtros
          </button>
        </div>
      )}

      {catalogoVacio ? (
        <div className={`${estilos.vacio} anim-entrar-arriba`}>
          <span className={estilos.iconoVacio}>
            <IconoPlanes tamano={32} />
          </span>
          <h2>Aún no hay planes</h2>
          <p>
            {general
              ? "Crea el primero: se elige al registrar o renovar a un socio."
              : "Cuando la administración general cree uno, aparecerá aquí."}
          </p>
          {general && (
            <Boton tamano="compacto" icono={<IconoMas />} onClick={() => setVentana({ tipo: "alta" })}>
              Crear el primer plan
            </Boton>
          )}
        </div>
      ) : (
        <div className={`${estilos.contenido} anim-entrar-arriba`} style={{ "--retraso": "320ms" } as CSSProperties}>
          <div className={estilos.lista}>
            {planes.map((plan) => (
              <TarjetaPlan
                key={plan.identificador}
                plan={plan}
                elegido={seleccion !== undefined && codigoDe(seleccion.identificador) === codigoDe(plan.identificador)}
                onElegir={() => setElegido(plan.identificador)}
              />
            ))}
            {planes.length === 0 && <p className={estilos.sinResultados}>Ningún plan coincide con los filtros.</p>}
          </div>
          {ancha && <div className={estilos.detalle}>{ficha}</div>}
        </div>
      )}

      {/* Pantalla angosta: el detalle se abre como panel */}
      {!ancha && seleccion && !ventana && (
        <PanelLateral titulo="Detalle del plan" onCerrar={() => setElegido(null)}>
          {ficha}
        </PanelLateral>
      )}

      {(ventana?.tipo === "alta" || ventana?.tipo === "edicion") && (
        <FormularioPlan
          plan={ventana.tipo === "edicion" ? ventana.plan : undefined}
          onCerrar={() => setVentana(null)}
          onActualizado={recargar}
          onGuardado={(plan, creado) => {
            setVentana(null);
            setElegido(plan.identificador);
            recargar();
            const precio = `${plan.precio_texto} / ${plan.periodo_texto}`;
            avisar("exito", creado ? "Plan creado" : "Cambios guardados", `${plan.nombre} · ${precio}`);
          }}
        />
      )}

      {ventana?.tipo === "desactivar" && (
        <Confirmacion
          titulo="¿Desactivar este plan?"
          boton="Desactivar plan"
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() => void cambiarEstado(ventana.plan, false)}
        >
          <p>
            <strong>{ventana.plan.nombre}</strong> dejará de ofrecerse al registrar o renovar socios.
          </p>
          <ul>
            <li>Los socios que ya lo tienen siguen con él hasta su fecha de fin.</li>
            <li>Puedes volver a activarlo cuando quieras.</li>
          </ul>
        </Confirmacion>
      )}

      {ventana?.tipo === "eliminar" && (
        <Confirmacion
          titulo="¿Eliminar este plan?"
          boton="Eliminar plan"
          peligro
          procesando={procesando}
          onCerrar={() => setVentana(null)}
          onConfirmar={() => void eliminar(ventana.plan)}
        >
          <p>
            <strong>{ventana.plan.nombre}</strong> saldrá del catálogo.
          </p>
          <ul>
            <li>Úsalo solo si lo creaste por error y nadie lo compró; si ya se vendió, desactívalo.</li>
            <li>Su historial se conserva en la bitácora.</li>
          </ul>
        </Confirmacion>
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

/** "+5 pp frente a los 30 días anteriores" o, sin vencimientos, de qué se trata. */
function textoTasa(tasa: ResumenPlanes["tasa_renovacion"] | undefined): string | undefined {
  if (!tasa) return undefined;
  if (tasa.porcentaje === null) return "Sin vencimientos en los últimos 30 días";
  if (tasa.variacion_pp === null) return "De lo que venció en los últimos 30 días";
  const signo = tasa.variacion_pp > 0 ? "↑ +" : tasa.variacion_pp < 0 ? "↓ " : "";
  return `${signo}${tasa.variacion_pp} pp frente a los 30 días anteriores`;
}

interface PropsConfirmacion {
  titulo: string;
  boton: string;
  peligro?: boolean;
  procesando: boolean;
  onConfirmar: () => void;
  onCerrar: () => void;
  children: ReactNode;
}

function Confirmacion({ titulo, boton, peligro = false, procesando, onConfirmar, onCerrar, children }: PropsConfirmacion) {
  return (
    <Dialogo titulo={titulo} bloqueado={procesando} onCerrar={onCerrar}>
      <div className={`${estilos.advertencia} ${peligro ? estilos.advertenciaPeligro : ""}`}>{children}</div>
      <div className={estilos.accionesDialogo}>
        <Boton variante="discreto" onClick={onCerrar} deshabilitado={procesando}>
          Cancelar
        </Boton>
        <Boton variante={peligro ? "peligro" : "primario"} tamano="compacto" cargando={procesando} onClick={onConfirmar}>
          {boton}
        </Boton>
      </div>
    </Dialogo>
  );
}
