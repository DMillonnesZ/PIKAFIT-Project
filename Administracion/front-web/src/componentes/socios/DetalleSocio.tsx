import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { Boton } from "@/componentes/ui/Boton";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { sociosServicio } from "@/servicios/sociosServicio";
import type { DetalleSocio as Detalle } from "@/tipos/socios";
import { iniciales } from "@/utils/nombres";
import { formatearTelefono } from "@/utils/sedes";
import { formatearDia, formatearDiaDe } from "@/utils/tiempo";
import { HistorialAsistencias } from "./HistorialAsistencias";
import { InsigniaEstado } from "./InsigniaEstado";
import estilos from "./DetalleSocio.module.css";

interface Props {
  identificador: string;
  /** Cambia cuando se edita, renueva o cambia el estado: vuelve a pedir el detalle. */
  version: number;
  onEditar: (socio: Detalle) => void;
  onRenovar: (socio: Detalle) => void;
  onCambiarEstado: (socio: Detalle) => void;
  onCerrar: () => void;
}

/** Detalle del socio: datos, membresía actual, asistencias e historial de membresías. */
export function DetalleSocio({ identificador, version, onEditar, onRenovar, onCambiarEstado, onCerrar }: Props) {
  const [socio, setSocio] = useState<Detalle | null>(null);
  const [fallo, setFallo] = useState(false);

  useEffect(() => {
    const control = new AbortController();
    sociosServicio
      .obtener(identificador, { signal: control.signal })
      .then((detalle) => {
        setSocio(detalle);
        setFallo(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [identificador, version]);

  return (
    <PanelLateral
      titulo="Detalle del socio"
      onCerrar={onCerrar}
      pie={
        socio && (
          <>
            <Boton variante="discreto" onClick={() => onCambiarEstado(socio)}>
              {socio.activo ? "Desactivar cuenta" : "Reactivar cuenta"}
            </Boton>
            <Boton variante="enlace" onClick={() => onEditar(socio)}>
              Editar datos
            </Boton>
            {socio.activo && (
              <Boton tamano="compacto" onClick={() => onRenovar(socio)}>
                Renovar membresía
              </Boton>
            )}
          </>
        )
      }
    >
      {fallo && <p className={estilos.vacio}>No se pudo cargar el socio. Inténtalo más tarde.</p>}
      {!socio && !fallo && <p className={estilos.vacio}>Cargando…</p>}
      {socio && (
        <div className={estilos.detalle}>
          <header className={estilos.cabecera}>
            <span className={estilos.avatar} aria-hidden="true">
              {iniciales(socio.nombres, socio.apellidos)}
            </span>
            <div className={estilos.titulo}>
              <h3>{socio.nombre_completo}</h3>
              <p>
                Socio desde el {formatearDiaDe(socio.fecha_alta)} · {socio.sede?.nombre ?? "Sin sede"}
              </p>
            </div>
            <InsigniaEstado estado={socio.estado} />
          </header>

          <section className={estilos.bloque}>
            <h4>Membresía actual</h4>
            <div className={estilos.membresia}>
              <span className={estilos.filaPlan}>
                <strong>{socio.membresia.plan.nombre}</strong>
                {socio.membresia.plan.identificador && (
                  <Link
                    className={estilos.verPlan}
                    to={`${RUTAS.planes}?plan=${encodeURIComponent(socio.membresia.plan.identificador)}`}
                  >
                    Ver plan →
                  </Link>
                )}
              </span>
              <span>
                {formatearDia(socio.membresia.fecha_inicio)} – {formatearDia(socio.membresia.fecha_fin)}
              </span>
              <span className={estilos.estadoDetalle}>{socio.estado_detalle}</span>
            </div>
          </section>

          <section className={estilos.bloque}>
            <h4>Datos</h4>
            <dl className={estilos.lista}>
              <div>
                <dt>DNI</dt>
                <dd>{socio.dni}</dd>
              </div>
              <div>
                <dt>Correo de Google</dt>
                <dd>{socio.correo}</dd>
              </div>
              <div>
                <dt>Teléfono</dt>
                <dd>{socio.telefono ? formatearTelefono(socio.telefono) : "—"}</dd>
              </div>
            </dl>
          </section>

          <HistorialAsistencias
            key={`${socio.identificador}-${version}`}
            identificador={socio.identificador}
            detalle={socio.asistencia_detalle}
            sinAsistir={socio.sin_asistir}
          />

          <section className={estilos.bloque}>
            <h4>Historial de membresías</h4>
            <ol className={estilos.historial}>
              {socio.membresias.map((membresia, i) => (
                <li key={`${membresia.fecha_registro}-${i}`}>
                  <div className={estilos.filaHistorial}>
                    <strong>{membresia.plan}</strong>
                    <span className={estilos.precio}>{membresia.precio_texto}</span>
                  </div>
                  <span>
                    {formatearDia(membresia.fecha_inicio)} – {formatearDia(membresia.fecha_fin)} ·{" "}
                    {membresia.tipo_texto}
                  </span>
                  <small>
                    Registrada por {membresia.registrada_por} el {formatearDiaDe(membresia.fecha_registro)}
                  </small>
                </li>
              ))}
            </ol>
          </section>
        </div>
      )}
    </PanelLateral>
  );
}
