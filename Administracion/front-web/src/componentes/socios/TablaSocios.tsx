import { Link } from "react-router-dom";
import { EstadoVacio } from "@/componentes/inicio/EstadoVacio";
import { IconoUsuarios } from "@/componentes/ui/Iconos";
import { MenuAcciones } from "@/componentes/ui/MenuAcciones";
import { TONOS_CUENTA_APP } from "@/constantes/socios";
import { RUTAS } from "@/rutas/rutas";
import type { Socio } from "@/tipos/socios";
import { formatearTelefono } from "@/utils/sedes";
import { formatearDiaDe, formatearMomento } from "@/utils/tiempo";
import { iniciales } from "@/utils/nombres";
import { InsigniaEstado } from "./InsigniaEstado";
import estilos from "./TablaSocios.module.css";

interface Props {
  socios: readonly Socio[];
  /** Administración general: muestra la columna Sede. */
  conSede: boolean;
  /** Texto cuando no hay filas (sin socios o sin coincidencias). */
  vacio: string;
  cargando: boolean;
  onVer: (socio: Socio) => void;
  onEditar: (socio: Socio) => void;
  onRenovar: (socio: Socio) => void;
  onCambiarEstado: (socio: Socio) => void;
  onEnviarCodigo: (socio: Socio) => void;
}

/** Por qué no se puede enviar un código ahora (el back decide si se puede). */
function motivoSinCodigo(socio: Socio): string | undefined {
  if (socio.cuenta_app?.reenviable) return undefined;
  if (!socio.activo) return "Reactiva la cuenta para enviarle un código";
  return "Ya le estamos enviando un código";
}

/** Tabla de socios de la página actual. En pantallas angostas se desplaza de lado. */
export function TablaSocios({
  socios,
  conSede,
  vacio,
  cargando,
  onVer,
  onEditar,
  onRenovar,
  onCambiarEstado,
  onEnviarCodigo,
}: Props) {
  if (socios.length === 0) {
    return (
      <div className={estilos.vacio}>
        <EstadoVacio Icono={IconoUsuarios} texto={cargando ? "Cargando los socios…" : vacio} />
      </div>
    );
  }

  return (
    <div className={`${estilos.contenedor} ${cargando ? estilos.cargando : ""}`} aria-busy={cargando || undefined}>
      <table className={estilos.tabla}>
        <thead>
          <tr>
            <th scope="col">Nombre</th>
            <th scope="col">Correo</th>
            <th scope="col">Teléfono</th>
            <th scope="col">Plan</th>
            <th scope="col">Estado</th>
            <th scope="col">Última asistencia</th>
            <th scope="col">Fecha de alta</th>
            {conSede && <th scope="col">Sede</th>}
            <th scope="col" className={estilos.derecha}>
              Acciones
            </th>
          </tr>
        </thead>
        <tbody>
          {socios.map((socio) => (
            <tr key={socio.identificador} className={socio.activo ? "" : estilos.inactivo}>
              <td>
                <button type="button" className={estilos.persona} onClick={() => onVer(socio)}>
                  <span className={estilos.avatar} aria-hidden="true">
                    {iniciales(socio.nombres, socio.apellidos)}
                  </span>
                  <span className={estilos.textos}>
                    <span className={estilos.nombre}>{socio.nombre_completo}</span>
                    <span className={estilos.secundario}>DNI {socio.dni}</span>
                  </span>
                </button>
              </td>
              <td>
                <span className={estilos.textos}>
                  <span className={estilos.secundario}>{socio.correo}</span>
                  {/* Mientras no active su cuenta, se ve en qué va */}
                  {socio.cuenta_app && socio.cuenta_app.estado !== "activa" && (
                    <span className={`${estilos.app} ${estilos[TONOS_CUENTA_APP[socio.cuenta_app.estado]]}`}>
                      {socio.cuenta_app.estado_texto}
                    </span>
                  )}
                </span>
              </td>
              <td className={estilos.numero}>{socio.telefono ? formatearTelefono(socio.telefono) : "—"}</td>
              <td>
                {socio.membresia.plan.identificador ? (
                  <Link
                    className={estilos.enlace}
                    to={`${RUTAS.planes}?plan=${encodeURIComponent(socio.membresia.plan.identificador)}`}
                  >
                    {socio.membresia.plan.nombre}
                  </Link>
                ) : (
                  socio.membresia.plan.nombre
                )}
              </td>
              <td>
                <InsigniaEstado estado={socio.estado} detalle={socio.estado_detalle} />
              </td>
              <td>
                <span className={estilos.asistencia}>
                  <span className={socio.sin_asistir ? estilos.sinAsistir : ""}>{socio.asistencia_detalle}</span>
                  {socio.ultima_asistencia && (
                    <span className={estilos.secundario}>{formatearMomento(socio.ultima_asistencia)}</span>
                  )}
                </span>
              </td>
              <td className={estilos.numero}>{formatearDiaDe(socio.fecha_alta)}</td>
              {conSede && <td>{socio.sede?.nombre ?? "—"}</td>}
              <td className={estilos.derecha}>
                <MenuAcciones
                  etiqueta={`Acciones de ${socio.nombre_completo}`}
                  acciones={[
                    { etiqueta: "Ver detalle", onElegir: () => onVer(socio) },
                    { etiqueta: "Editar datos", onElegir: () => onEditar(socio) },
                    {
                      etiqueta: "Renovar membresía",
                      onElegir: () => onRenovar(socio),
                      motivo: socio.activo ? undefined : "Reactiva la cuenta para renovar",
                    },
                    ...(socio.cuenta_app && socio.cuenta_app.estado !== "activa"
                      ? [
                          {
                            etiqueta: "Enviar código de activación",
                            onElegir: () => onEnviarCodigo(socio),
                            motivo: motivoSinCodigo(socio),
                          },
                        ]
                      : []),
                    {
                      etiqueta: socio.activo ? "Desactivar cuenta" : "Reactivar cuenta",
                      onElegir: () => onCambiarEstado(socio),
                      peligro: socio.activo,
                    },
                  ]}
                />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
