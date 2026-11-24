import { useEffect, useState } from "react";
import { MapaUbicacion } from "@/componentes/sedes/MapaUbicacion";
import { IconoClinicas, IconoEditar, IconoReloj, IconoUbicacion } from "@/componentes/ui/Iconos";
import { MenuAcciones, type AccionMenu } from "@/componentes/ui/MenuAcciones";
import { DIAS_SEMANA } from "@/constantes/clinicas";
import { TEXTO_ESTADO } from "@/constantes/personal";
import { clinicasServicio } from "@/servicios/clinicasServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import type { Clinica, EventoHistorial } from "@/tipos/clinicas";
import { enlaceGoogleMaps } from "@/utils/googleMaps";
import { iniciales } from "@/utils/nombres";
import { formatearTelefono, zonaDe } from "@/utils/sedes";
import { formatearHace } from "@/utils/tiempo";
import estilos from "./FichaClinica.module.css";

type Pestana = "resumen" | "guia" | "personal" | "historial";

interface Props {
  clinica: Clinica;
  /** Gerencia general: edita la afiliación y ve el historial. Un jefe de sede solo consulta. */
  puedeGestionar: boolean;
  onEditar: () => void;
  onCambiarEstado: () => void;
  onEliminar: () => void;
}

/** Motivo por el que no se puede eliminar (la misma regla del back): solo se elimina una clínica sin personal. */
function bloqueoEliminar(clinica: Clinica): string | undefined {
  if (clinica.jefes?.length) return "Tiene un jefe de clínica: elimínalo antes en Personal";
  if (clinica.recepcionistas) return "Ya tiene recepcionistas: desactívala en su lugar";
  return undefined;
}

/** Detalle de una clínica: encabezado y pestañas Resumen · Guía · Personal · Historial. */
export function FichaClinica({ clinica, puedeGestionar, onEditar, onCambiarEstado, onEliminar }: Props) {
  const [pestana, setPestana] = useState<Pestana>("resumen");
  const pestanas: { id: Pestana; texto: string }[] = [
    { id: "resumen", texto: "Resumen" },
    { id: "guia", texto: "Guía" },
    { id: "personal", texto: "Personal" },
    ...(puedeGestionar ? [{ id: "historial" as const, texto: "Historial" }] : []),
  ];
  const acciones: AccionMenu[] = [
    { etiqueta: clinica.activa ? "Desactivar" : "Activar", onElegir: onCambiarEstado },
    { etiqueta: "Eliminar", onElegir: onEliminar, peligro: true, motivo: bloqueoEliminar(clinica) },
  ];

  return (
    <article className={estilos.ficha}>
      <header className={estilos.cabecera}>
        {clinica.foto_url ? (
          <img className={estilos.foto} src={clinica.foto_url} alt={`Foto de ${clinica.nombre}`} />
        ) : (
          <div className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
            <IconoClinicas tamano={34} />
          </div>
        )}
        <div className={estilos.datos}>
          <div className={estilos.titulo}>
            <h2>{clinica.nombre}</h2>
            <span className={`${estilos.estado} ${clinica.activa ? estilos.activa : ""}`}>
              <span className={estilos.punto} aria-hidden="true" />
              {clinica.activa ? "Activa" : "Inactiva"}
            </span>
          </div>
          <p className={estilos.linea}>
            <IconoUbicacion tamano={15} />
            {clinica.direccion}, {zonaDe(clinica)}
          </p>
          <p className={estilos.linea}>
            <IconoReloj tamano={15} />
            {clinica.horario_resumen}
          </p>
        </div>
        {puedeGestionar && (
          <div className={estilos.acciones}>
            <button type="button" className={estilos.editar} onClick={onEditar}>
              <IconoEditar tamano={16} />
              Editar clínica
            </button>
            <MenuAcciones etiqueta={`Más acciones de ${clinica.nombre}`} acciones={acciones} />
          </div>
        )}
      </header>

      <div className={estilos.pestanas} role="tablist" aria-label="Secciones de la clínica">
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
        {pestana === "resumen" && <Resumen clinica={clinica} />}
        {pestana === "guia" && <Guia clinica={clinica} />}
        {pestana === "personal" && <Personal clinica={clinica} puedeGestionar={puedeGestionar} />}
        {pestana === "historial" && <Historial clinica={clinica} />}
      </div>
    </article>
  );
}

function Resumen({ clinica }: { clinica: Clinica }) {
  const posicion =
    clinica.latitud !== null && clinica.longitud !== null ? { lat: clinica.latitud, lng: clinica.longitud } : null;
  return (
    <div className={estilos.resumen}>
      {clinica.descripcion && <p className={estilos.descripcion}>{clinica.descripcion}</p>}
      <div className={estilos.bloques}>
        <section className={estilos.bloque}>
          <h3>Contacto</h3>
          <dl className={estilos.lista}>
            <div>
              <dt>Teléfono</dt>
              <dd>
                <a href={`tel:${clinica.telefono}`}>{formatearTelefono(clinica.telefono)}</a>
              </dd>
            </div>
            <div>
              <dt>Correo</dt>
              <dd>{clinica.correo ? <a href={`mailto:${clinica.correo}`}>{clinica.correo}</a> : "—"}</dd>
            </div>
            <div>
              <dt>RUC</dt>
              <dd>{clinica.ruc}</dd>
            </div>
          </dl>
        </section>
        <section className={estilos.bloque}>
          <h3>Horario de atención</h3>
          <ul className={estilos.horario}>
            {clinica.horario.map((dia, i) => (
              <li key={dia.dia} className={dia.abierto ? "" : estilos.cerrado}>
                <span>{DIAS_SEMANA[i].nombre}</span>
                <span>{dia.abierto ? `${dia.apertura} – ${dia.cierre}` : "Cerrado"}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>
      <section className={estilos.bloque}>
        <div className={estilos.cabeceraBloque}>
          <h3>Ubicación</h3>
          {posicion && (
            <a href={enlaceGoogleMaps(posicion)} target="_blank" rel="noreferrer">
              Ver en Google Maps
            </a>
          )}
        </div>
        {posicion ? (
          <MapaUbicacion key={clinica.identificador} posicion={posicion} titulo={`Ubicación de ${clinica.nombre}`} />
        ) : (
          <p className={estilos.vacio}>Aún no se marcó en el mapa.</p>
        )}
      </section>
    </div>
  );
}

function Guia({ clinica }: { clinica: Clinica }) {
  return (
    <section className={estilos.bloque}>
      <h3>Lo que el socio debe llevar o cumplir</h3>
      <ol className={estilos.guia}>
        {clinica.guia.map((paso, i) => (
          <li key={paso}>
            <span className={estilos.numero}>{i + 1}</span>
            {paso}
          </li>
        ))}
      </ol>
      {clinica.requisitos.length === 0 && (
        <p className={estilos.vacio}>Aún no tiene requisitos propios. Los agrega la clínica desde su panel.</p>
      )}
    </section>
  );
}

/** Sus jefes y cuántos recepcionistas tiene: a los recepcionistas los gestiona la propia clínica. */
function Personal({ clinica, puedeGestionar }: { clinica: Clinica; puedeGestionar: boolean }) {
  const jefes = clinica.jefes ?? [];
  const recepcionistas = clinica.recepcionistas ?? 0;
  return (
    <div className={estilos.resumen}>
      {jefes.length === 0 ? (
        <p className={estilos.vacio}>
          {puedeGestionar
            ? "Aún no tiene jefe de clínica. Regístralo en Personal con el cargo Jefe de clínica."
            : "Aún no tiene jefe de clínica."}
        </p>
      ) : (
        <ul className={estilos.personas}>
          {jefes.map((jefe) => (
            <li key={jefe.identificador}>
              <span className={estilos.avatar} aria-hidden="true">
                {iniciales(jefe.nombre)}
              </span>
              <span className={estilos.persona}>
                {jefe.nombre}
                <small>Jefe de clínica</small>
              </span>
              <span className={`${estilos.estadoPersona} ${estilos[jefe.estado]}`}>{TEXTO_ESTADO[jefe.estado]}</span>
            </li>
          ))}
        </ul>
      )}
      <p className={estilos.descripcion}>
        {recepcionistas === 0
          ? "La clínica aún no registra recepcionistas."
          : `La clínica registró ${recepcionistas} ${recepcionistas === 1 ? "recepcionista" : "recepcionistas"}.`}{" "}
        Los gestiona su jefe desde el panel de la clínica.
      </p>
    </div>
  );
}

function Historial({ clinica }: { clinica: Clinica }) {
  const [eventos, setEventos] = useState<EventoHistorial[] | null>(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    clinicasServicio
      .historial(clinica.identificador, { signal: control.signal })
      .then(setEventos)
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [clinica]);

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
