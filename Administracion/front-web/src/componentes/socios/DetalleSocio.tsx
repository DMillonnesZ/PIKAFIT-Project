import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { Boton } from "@/componentes/ui/Boton";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { intervaloRefresco } from "@/constantes/socios";
import { useRefresco } from "@/hooks/useRefresco";
import { RUTAS } from "@/rutas/rutas";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { sociosServicio } from "@/servicios/sociosServicio";
import type { CuentaApp, DetalleSocio as Detalle } from "@/tipos/socios";
import { iniciales } from "@/utils/nombres";
import { formatearTelefono } from "@/utils/sedes";
import { formatearDia, formatearDiaDe, formatearFechaHora } from "@/utils/tiempo";
import { HistorialAsistencias } from "./HistorialAsistencias";
import { InsigniaCuentaApp, InsigniaEstado } from "./InsigniaEstado";
import estilos from "./DetalleSocio.module.css";

interface Props {
  identificador: string;
  /** Cambia cuando se edita, renueva o cambia el estado: vuelve a pedir el detalle. */
  version: number;
  onEditar: (socio: Detalle) => void;
  onRenovar: (socio: Detalle) => void;
  onCambiarEstado: (socio: Detalle) => void;
  onEnviarCodigo: (socio: Detalle) => void;
  /** Se está enviando el código desde este detalle. */
  enviandoCodigo: boolean;
  /** La cuenta en PikaFit cambió (salió el código o se activó): la tabla se actualiza. */
  onCuentaCambiada: () => void;
  onCerrar: () => void;
}

/** Qué pasa con la cuenta del socio en PikaFit (web y app) y qué puede hacer el administrador. */
function descripcionCuenta(cuenta: CuentaApp, activo: boolean): string {
  if (cuenta.estado === "activa") {
    const desde = cuenta.activada ? ` Activó su cuenta el ${formatearDiaDe(cuenta.activada)}.` : "";
    return `Entra a PikaFit, en la web o en la app, con su correo y su contraseña.${desde}`;
  }
  if (!activo) return "Al reactivar su cuenta, le enviaremos un código nuevo para que la active.";
  switch (cuenta.estado) {
    case "pendiente":
      return `Le enviamos un código a su correo para que active su cuenta y cree su contraseña.${
        cuenta.codigo_vence ? ` Vence el ${formatearFechaHora(cuenta.codigo_vence)}.` : ""
      }`;
    case "codigo_vencido":
      return "Su código venció antes de que activara su cuenta. Envíale uno nuevo para que pueda entrar a PikaFit.";
    case "enviando":
      return "Le estamos enviando a su correo el código para activar su cuenta…";
    default:
      return "No tiene un código para activar su cuenta con su correo actual. Envíale uno para que pueda entrar a PikaFit.";
  }
}

/** Detalle del socio: datos, acceso a PikaFit, membresía actual, asistencias e historial de membresías. */
export function DetalleSocio({
  identificador,
  version,
  onEditar,
  onRenovar,
  onCambiarEstado,
  onEnviarCodigo,
  enviandoCodigo,
  onCuentaCambiada,
  onCerrar,
}: Props) {
  const [socio, setSocio] = useState<Detalle | null>(null);
  const [fallo, setFallo] = useState(false);
  // Al día sin recargar: al volver a la pestaña y, mientras el código no sale o la cuenta no se activa, cada pocos
  // segundos
  const refresco = useRefresco(intervaloRefresco([socio?.cuenta_app?.estado]));
  const estadoAnterior = useRef<string | undefined>(undefined);
  const avisarCambio = useRef(onCuentaCambiada);

  useEffect(() => {
    avisarCambio.current = onCuentaCambiada;
  }, [onCuentaCambiada]);

  useEffect(() => {
    const control = new AbortController();
    sociosServicio
      .obtener(identificador, { signal: control.signal })
      .then((detalle) => {
        const estado = detalle.cuenta_app?.estado;
        // La cuenta cambió (salió el código o la activó): la tabla también se actualiza
        if (estadoAnterior.current !== undefined && estadoAnterior.current !== estado) avisarCambio.current();
        estadoAnterior.current = estado;
        setSocio(detalle);
        setFallo(false);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFallo(true);
      });
    return () => control.abort();
  }, [identificador, version, refresco]);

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

          {socio.cuenta_app && (
            <section className={estilos.bloque}>
              <h4>Acceso a PikaFit</h4>
              <div className={estilos.cuentaApp}>
                <div className={estilos.filaCuenta}>
                  <InsigniaCuentaApp cuenta={socio.cuenta_app} />
                  {socio.cuenta_app.reenviable && (
                    <Boton variante="enlace" cargando={enviandoCodigo} onClick={() => onEnviarCodigo(socio)}>
                      {socio.cuenta_app.estado === "sin_codigo" ? "Enviar código" : "Enviar código nuevo"}
                    </Boton>
                  )}
                </div>
                <p>{descripcionCuenta(socio.cuenta_app, socio.activo)}</p>
              </div>
            </section>
          )}

          <section className={estilos.bloque}>
            <h4>Datos</h4>
            <dl className={estilos.lista}>
              <div>
                <dt>DNI</dt>
                <dd>{socio.dni}</dd>
              </div>
              <div>
                <dt>Correo</dt>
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
