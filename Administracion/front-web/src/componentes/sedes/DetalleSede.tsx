import type { ReactNode } from "react";
import { Boton } from "@/componentes/ui/Boton";
import { IconoSedes } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import type { Sede } from "@/tipos/sedes";
import { enlaceGoogleMaps } from "@/utils/googleMaps";
import { iniciales } from "@/utils/nombres";
import { formatearTelefono, horarioDe, zonaDe } from "@/utils/sedes";
import { MapaUbicacion } from "./MapaUbicacion";
import estilos from "./DetalleSede.module.css";

interface Props {
  sede: Sede;
  esTuya: boolean;
  /** Administración general: muestra "Editar". */
  puedeGestionar: boolean;
  onEditar: () => void;
  onCerrar: () => void;
}

function Dato({ etiqueta, children }: { etiqueta: string; children: ReactNode }) {
  return (
    <div className={estilos.dato}>
      <dt>{etiqueta}</dt>
      <dd>{children}</dd>
    </div>
  );
}

/** Ficha de solo lectura de la sede: foto, datos, mapa y administradores asignados. */
export function DetalleSede({ sede, esTuya, puedeGestionar, onEditar, onCerrar }: Props) {
  const posicion = sede.latitud !== null && sede.longitud !== null ? { lat: sede.latitud, lng: sede.longitud } : null;

  return (
    <PanelLateral
      titulo={sede.nombre}
      descripcion={sede.descripcion || undefined}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar}>
            Cerrar
          </Boton>
          {puedeGestionar && (
            <Boton tamano="compacto" onClick={onEditar}>
              Editar sede
            </Boton>
          )}
        </>
      }
    >
      <div className={estilos.detalle}>
        {sede.foto_url ? (
          <img className={estilos.foto} src={sede.foto_url} alt={`Foto de ${sede.nombre}`} />
        ) : (
          <div className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
            <IconoSedes tamano={36} />
          </div>
        )}

        <div className={estilos.marcas}>
          <span className={`${estilos.marca} ${sede.activa ? estilos.activa : ""}`}>
            {sede.activa ? "Activa" : "Inactiva"}
          </span>
          {sede.principal && (
            <span className={`${estilos.marca} ${estilos.principal}`}>
              Sede principal
            </span>
          )}
          {esTuya && <span className={estilos.marca}>Tu sede</span>}
        </div>

        <dl className={estilos.datos}>
          <Dato etiqueta="Dirección">
            {sede.direccion}
            <small>{zonaDe(sede)}</small>
          </Dato>
          <Dato etiqueta="Horario">{horarioDe(sede)}</Dato>
          <Dato etiqueta="Teléfono">
            <a href={`tel:${sede.telefono}`}>{formatearTelefono(sede.telefono)}</a>
            {sede.telefono_secundario && (
              <a href={`tel:${sede.telefono_secundario}`}>{formatearTelefono(sede.telefono_secundario)}</a>
            )}
          </Dato>
          <Dato etiqueta="Correo">
            {sede.correo ? <a href={`mailto:${sede.correo}`}>{sede.correo}</a> : <span className={estilos.vacio}>—</span>}
          </Dato>
        </dl>

        <section className={estilos.bloque}>
          <div className={estilos.cabeceraBloque}>
            <h3>Ubicación</h3>
            {posicion && (
              <a href={enlaceGoogleMaps(posicion)} target="_blank" rel="noreferrer">
                Abrir en Google Maps
              </a>
            )}
          </div>
          {posicion ? (
            <MapaUbicacion posicion={posicion} titulo={`Ubicación de ${sede.nombre}`} />
          ) : (
            <p className={estilos.vacio}>Aún no se marcó en el mapa.</p>
          )}
        </section>

        <section className={estilos.bloque}>
          <div className={estilos.cabeceraBloque}>
            <h3>Administradores asignados</h3>
            <span className={estilos.contador}>{sede.administradores.length}</span>
          </div>
          {sede.administradores.length ? (
            <ul className={estilos.administradores}>
              {sede.administradores.map((administrador) => (
                <li key={administrador.identificador}>
                  <span className={estilos.avatar} aria-hidden="true">
                    {iniciales(administrador.nombre)}
                  </span>
                  {administrador.nombre}
                </li>
              ))}
            </ul>
          ) : (
            <p className={estilos.vacio}>
              {puedeGestionar ? "Asígnale administradores desde Personal." : "Sin administradores asignados."}
            </p>
          )}
        </section>
      </div>
    </PanelLateral>
  );
}
