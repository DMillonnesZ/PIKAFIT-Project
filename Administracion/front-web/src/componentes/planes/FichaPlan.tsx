import { useEffect, useState, type ComponentType } from "react";
import { Link, useNavigate } from "react-router-dom";
import { GrupoAvatares } from "@/componentes/ui/GrupoAvatares";
import { Paginacion } from "@/componentes/ui/Paginacion";
import {
  IconoCalendarioCheck,
  IconoEditar,
  IconoPlanes,
  IconoRenovar,
  IconoUsuarioMas,
  IconoUsuarioMenos,
  IconoUsuarios,
} from "@/componentes/ui/Iconos";
import { MenuAcciones, type AccionMenu } from "@/componentes/ui/MenuAcciones";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { planesServicio } from "@/servicios/planesServicio";
import type {
  DetallePlan,
  EventoHistorialPlan,
  NumeroDelMes,
  PaginaSuscripciones,
  Plan,
  Suscripcion,
} from "@/tipos/planes";
import { formatearDia, formatearFechaCorta, formatearHace, formatearMomento } from "@/utils/tiempo";
import { GraficaBarras } from "@/componentes/inicio/GraficaBarras";
import { MiniaturaPlan } from "./MiniaturaPlan";
import { TarjetaVistaPlan } from "./TarjetaVistaPlan";
import estilos from "./FichaPlan.module.css";

type Pestana = "resumen" | "suscripciones" | "historial";

interface Props {
  /** El plan de la lista: con él se pinta la cabecera mientras llega el detalle con sus números. */
  plan: Plan;
  /** Sube tras cada cambio del plan: vuelve a pedir el detalle. */
  version: number;
  /** Administración general: edita, activa, desactiva, elimina y ve el historial. */
  puedeGestionar: boolean;
  onEditar: (plan: DetallePlan) => void;
  onCambiarEstado: (plan: Plan) => void;
  onEliminar: (plan: Plan) => void;
}

const COLORES = {
  nuevas: "var(--color-primario)",
  renovaciones: "var(--color-exito)",
  vencidas: "var(--color-peligro)",
};

const textoActivas = (total: number) => `${total} ${total === 1 ? "suscripción activa" : "suscripciones activas"}`;

/** Socios que tienen este plan, en la pantalla de Socios. */
const rutaSocios = (plan: Plan) => `${RUTAS.socios}?plan=${encodeURIComponent(plan.identificador)}`;

/** Detalle de un plan: cabecera y pestañas Resumen · Suscripciones · Historial. */
export function FichaPlan({ plan, version, puedeGestionar, onEditar, onCambiarEstado, onEliminar }: Props) {
  const navegar = useNavigate();
  const [pestana, setPestana] = useState<Pestana>("resumen");
  const [detalle, setDetalle] = useState<DetallePlan | null>(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .obtener(plan.identificador, { signal: control.signal })
      .then((datos) => {
        setDetalle(datos);
        setFallo(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [plan.identificador, version]);

  const actual = detalle ?? plan;
  const pestanas: { id: Pestana; texto: string }[] = [
    { id: "resumen", texto: "Resumen" },
    { id: "suscripciones", texto: "Suscripciones" },
    ...(puedeGestionar ? [{ id: "historial" as const, texto: "Historial" }] : []),
  ];
  const acciones: AccionMenu[] = [
    { etiqueta: "Ver socios con este plan", onElegir: () => void navegar(rutaSocios(actual)) },
    { etiqueta: actual.activo ? "Desactivar" : "Activar", onElegir: () => onCambiarEstado(actual) },
    {
      etiqueta: "Eliminar",
      onElegir: () => onEliminar(actual),
      peligro: true,
      motivo: actual.socios ? "Tiene socios: desactívalo en su lugar" : undefined,
    },
  ];

  return (
    <article className={estilos.ficha}>
      <header className={estilos.cabecera}>
        <MiniaturaPlan plan={actual} className={estilos.foto} claseVacia={estilos.sinFoto} tamanoIcono={34} />
        <div className={estilos.datos}>
          <div className={estilos.titulo}>
            <h2>{actual.nombre}</h2>
            <span className={`${estilos.estado} ${actual.activo ? estilos.activo : ""}`}>
              <span className={estilos.punto} aria-hidden="true" />
              {actual.activo ? "Activo" : "Inactivo"}
            </span>
          </div>
          <p className={estilos.linea}>
            <IconoPlanes tamano={15} />
            {actual.tipo_texto} · {actual.duracion_texto}
          </p>
          <p className={estilos.linea}>
            <IconoUsuarios tamano={15} />
            {detalle ? textoActivas(detalle.estadisticas.suscripciones_activas.total) : "Cargando…"}
          </p>
          <p className={estilos.linea}>
            <IconoCalendarioCheck tamano={15} />
            Creado: {formatearFechaCorta(actual.fecha_creacion)}
          </p>
        </div>
        <div className={estilos.acciones}>
          {puedeGestionar && (
            <button
              type="button"
              className={estilos.editar}
              disabled={!detalle}
              onClick={() => detalle && onEditar(detalle)}
            >
              <IconoEditar tamano={16} />
              Editar plan
            </button>
          )}
          <MenuAcciones
            etiqueta={`Más acciones de ${actual.nombre}`}
            acciones={puedeGestionar ? acciones : acciones.slice(0, 1)}
          />
        </div>
      </header>

      <div className={estilos.pestanas} role="tablist" aria-label="Secciones del plan">
        {pestanas.map(({ id, texto }) => (
          <button
            key={id}
            type="button"
            role="tab"
            aria-selected={pestana === id}
            className={`${estilos.pestana} ${pestana === id ? estilos.pestanaActiva : ""}`}
            onClick={() => setPestana(id)}
          >
            {texto}
          </button>
        ))}
      </div>

      <div className={estilos.contenido} role="tabpanel">
        {fallo && <p className={estilos.vacio}>No se pudo cargar el detalle del plan. Inténtalo más tarde.</p>}
        {!fallo && !detalle && pestana !== "historial" && <p className={estilos.vacio}>Cargando…</p>}
        {pestana === "resumen" && detalle && <Resumen plan={detalle} onVerTodas={() => setPestana("suscripciones")} />}
        {pestana === "suscripciones" && detalle && <Suscripciones plan={detalle} />}
        {pestana === "historial" && <Historial plan={actual} version={version} />}
      </div>
    </article>
  );
}

interface PropsDato {
  titulo: string;
  Icono: ComponentType<{ tamano?: number }>;
  numero: NumeroDelMes;
  /** La variación que sube es mala (vencidas sin renovar). */
  alReves?: boolean;
}

/** Número del plan con su variación frente al mes anterior. */
function Dato({ titulo, Icono, numero, alReves = false }: PropsDato) {
  const { variacion } = numero;
  const buena = variacion !== null && (alReves ? variacion < 0 : variacion > 0);
  const mala = variacion !== null && (alReves ? variacion > 0 : variacion < 0);
  return (
    <div className={estilos.dato}>
      <span className={estilos.iconoDato} aria-hidden="true">
        <Icono tamano={18} />
      </span>
      <span className={estilos.tituloDato}>{titulo}</span>
      <span className={estilos.valorDato}>
        {numero.total}
        {variacion !== null && variacion !== 0 && (
          <small
            className={buena ? estilos.sube : mala ? estilos.baja : undefined}
            title="Frente al mes anterior"
          >
            {variacion > 0 ? "↑ +" : "↓ "}
            {Math.abs(variacion)}%
          </small>
        )}
      </span>
    </div>
  );
}

function Resumen({ plan, onVerTodas }: { plan: DetallePlan; onVerTodas: () => void }) {
  const { estadisticas: numeros } = plan;
  const { rendimiento } = numeros;
  const series = [
    { nombre: "Nuevas suscripciones", valores: rendimiento.nuevas, color: COLORES.nuevas },
    { nombre: "Renovaciones", valores: rendimiento.renovaciones, color: COLORES.renovaciones },
    { nombre: "Vencidas sin renovar", valores: rendimiento.vencidas, color: COLORES.vencidas },
  ];
  const totales = [rendimiento.totales.nuevas, rendimiento.totales.renovaciones, rendimiento.totales.vencidas];

  return (
    <div className={estilos.resumen}>
      {plan.descripcion && <p className={estilos.descripcion}>{plan.descripcion}</p>}

      <div className={estilos.datosMes}>
        <Dato titulo="Suscripciones activas" Icono={IconoUsuarios} numero={numeros.suscripciones_activas} />
        <Dato titulo="Nuevas (mes)" Icono={IconoUsuarioMas} numero={numeros.nuevas_mes} />
        <Dato titulo="Renovaciones (mes)" Icono={IconoRenovar} numero={numeros.renovaciones_mes} />
        <Dato titulo="Vencidas sin renovar (mes)" Icono={IconoUsuarioMenos} numero={numeros.vencidas_mes} alReves />
      </div>

      <div className={estilos.bloques}>
        <section className={`${estilos.bloque} ${estilos.bloqueTarjeta}`}>
          <h3>Tarjeta en la app del socio</h3>
          <TarjetaVistaPlan
            plan={{ ...plan, fondo: plan.foto_url, icono: plan.icono_url }}
          />
          {!plan.beneficios.length && (
            <p className={estilos.vacio}>Aún no tiene beneficios. Agrégalos en Editar plan.</p>
          )}
        </section>

        <section className={estilos.bloque}>
          <h3>Precio y condiciones</h3>
          <dl className={estilos.condiciones}>
            <div>
              <dt>Precio</dt>
              <dd className={estilos.precio}>
                {plan.precio_texto} <small>/ {plan.periodo_texto}</small>
              </dd>
            </div>
            <div>
              <dt>Tipo de plan</dt>
              <dd>{plan.tipo_texto}</dd>
            </div>
            <div>
              <dt>Duración</dt>
              <dd>{plan.duracion_texto}</dd>
            </div>
            <div>
              <dt>Socios nuevos</dt>
              <dd>{plan.activo ? "Se ofrece" : "No se ofrece"}</dd>
            </div>
            <div className={estilos.conAvatares}>
              <dt>Socios con este plan</dt>
              <dd className={estilos.socios}>
                <GrupoAvatares
                  personas={plan.socios_muestra.map((socio) => ({ clave: socio.identificador, nombre: socio.nombre }))}
                  total={plan.socios}
                  etiqueta="Socios con este plan"
                  vacio=""
                />
                <span>{plan.socios}</span>
              </dd>
            </div>
          </dl>
          <Link className={estilos.botonBloque} to={rutaSocios(plan)}>
            <IconoUsuarios tamano={15} />
            Ver socios con este plan
          </Link>
        </section>
      </div>

      <div className={estilos.bloquesAbajo}>
        <section className={estilos.bloque}>
          <div className={estilos.cabeceraBloque}>
            <h3>Últimas suscripciones</h3>
            {plan.ultimas_suscripciones.length > 0 && (
              <button type="button" className={estilos.verTodas} onClick={onVerTodas}>
                Ver todas
              </button>
            )}
          </div>
          {plan.ultimas_suscripciones.length ? (
            <TablaSuscripciones suscripciones={plan.ultimas_suscripciones} compacta />
          ) : (
            <p className={estilos.vacio}>Aún nadie tiene este plan.</p>
          )}
        </section>

        <section className={estilos.bloque}>
          <h3>
            Rendimiento del plan <small>(últimos 30 días)</small>
          </h3>
          <GraficaBarras etiquetas={rendimiento.etiquetas} series={series} vacio="Sin movimientos en estos 30 días." />
          <ul className={estilos.leyenda}>
            {series.map((serie, i) => (
              <li key={serie.nombre}>
                <span className={estilos.puntoLeyenda} style={{ background: serie.color }} />
                {serie.nombre}
                <strong>{totales[i]}</strong>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </div>
  );
}

/** Tabla de membresías vendidas del plan. Compacta: fecha, socio (con su sede debajo) y estado. */
function TablaSuscripciones({ suscripciones, compacta = false }: { suscripciones: Suscripcion[]; compacta?: boolean }) {
  return (
    <div className={estilos.tablaDesplazable}>
      <table className={estilos.tabla}>
        <thead>
          <tr>
            <th scope="col">Fecha</th>
            <th scope="col">Socio</th>
            {!compacta && <th scope="col">Sede</th>}
            {!compacta && <th scope="col">Periodo</th>}
            {!compacta && <th scope="col">Tipo</th>}
            {!compacta && <th scope="col">Precio</th>}
            <th scope="col">Estado</th>
          </tr>
        </thead>
        <tbody>
          {suscripciones.map((suscripcion, i) => (
            <tr key={`${suscripcion.fecha_registro}-${i}`}>
              <td className={estilos.numero}>{formatearMomento(suscripcion.fecha_registro)}</td>
              <td className={estilos.socio}>
                {suscripcion.socio.identificador ? (
                  <Link
                    className={estilos.enlaceSocio}
                    to={`${RUTAS.socios}?socio=${encodeURIComponent(suscripcion.socio.identificador)}`}
                  >
                    {suscripcion.socio.nombre}
                  </Link>
                ) : (
                  suscripcion.socio.nombre
                )}
                {compacta && <small className={estilos.sedeFila}>{suscripcion.sede}</small>}
              </td>
              {!compacta && <td>{suscripcion.sede}</td>}
              {!compacta && (
                <td className={estilos.numero}>
                  {formatearDia(suscripcion.fecha_inicio)} – {formatearDia(suscripcion.fecha_fin)}
                </td>
              )}
              {!compacta && <td>{suscripcion.tipo_texto}</td>}
              {!compacta && <td className={estilos.numero}>{suscripcion.precio_texto}</td>}
              <td>
                <span className={`${estilos.estadoFila} ${estilos[suscripcion.estado]}`}>
                  {suscripcion.estado_texto}
                </span>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Suscripciones({ plan }: { plan: DetallePlan }) {
  const [pagina, setPagina] = useState(1);
  const [datos, setDatos] = useState<PaginaSuscripciones | null>(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .suscripciones(plan.identificador, pagina, { signal: control.signal })
      .then((respuesta) => {
        setDatos(respuesta);
        setFallo(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [plan, pagina]);

  if (fallo) return <p className={estilos.vacio}>No se pudieron cargar las suscripciones. Inténtalo más tarde.</p>;
  if (!datos) return <p className={estilos.vacio}>Cargando las suscripciones…</p>;
  if (datos.total === 0) return <p className={estilos.vacio}>Aún nadie tiene este plan.</p>;
  return (
    <div className={estilos.suscripciones}>
      <TablaSuscripciones suscripciones={datos.resultados} />
      <footer className={estilos.pie}>
        <p>
          Mostrando {datos.desde}–{datos.hasta} de {datos.total}{" "}
          {datos.total === 1 ? "suscripción" : "suscripciones"}
        </p>
        <Paginacion pagina={datos.pagina} paginas={datos.paginas} onCambiar={setPagina} />
      </footer>
    </div>
  );
}

function Historial({ plan, version }: { plan: Plan; version: number }) {
  const [eventos, setEventos] = useState<EventoHistorialPlan[] | null>(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    planesServicio
      .historial(plan.identificador, { signal: control.signal })
      .then(setEventos)
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [plan.identificador, version]);

  if (fallo) return <p className={estilos.vacio}>No se pudo cargar el historial. Inténtalo más tarde.</p>;
  if (!eventos) return <p className={estilos.vacio}>Cargando el historial…</p>;
  if (eventos.length === 0) return <p className={estilos.vacio}>Aún no hay cambios registrados.</p>;
  return (
    <ol className={estilos.historial}>
      {eventos.map((evento, i) => (
        <li key={`${evento.fecha}-${i}`}>
          <span className={estilos.marcaTiempo} aria-hidden="true" />
          <div>
            <p className={estilos.accion}>{evento.accion}</p>
            <p className={estilos.meta}>
              {evento.responsable} · <time dateTime={evento.fecha}>{formatearHace(evento.fecha)}</time>
            </p>
          </div>
        </li>
      ))}
    </ol>
  );
}
