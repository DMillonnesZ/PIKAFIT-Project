import { IconoEscanear, IconoUsuarios } from "@/componentes/ui/Iconos";
import type { Atencion } from "@/tipos/recepcion";
import { iniciales } from "@/utils/nombres";
import { horaDe } from "@/utils/tiempo";
import estilos from "./ListaPendientes.module.css";

interface Props {
  pendientes: readonly Atencion[] | null;
  /** La que está en la tarjeta del QR. */
  elegida: string | null;
  filtrada: boolean;
  onElegir: (atencion: Atencion) => void;
}

/** Socios que pidieron su atención en PikaFit (web o app) para esta clínica, por orden de llegada; cada uno con "Generar QR". */
export function ListaPendientes({ pendientes, elegida, filtrada, onElegir }: Props) {
  return (
    <section className={estilos.tarjeta}>
      <header className={estilos.cabecera}>
        <h2 className={estilos.titulo}>
          <IconoUsuarios tamano={22} />
          Solicitudes pendientes
        </h2>
        {pendientes && <span className={estilos.contador}>{pendientes.length}</span>}
      </header>
      {pendientes === null ? (
        <p className={estilos.vacio}>Cargando las solicitudes…</p>
      ) : pendientes.length === 0 ? (
        <p className={estilos.vacio}>
          {filtrada
            ? "Ninguna solicitud con ese DNI."
            : "Aún no hay solicitudes. Aparecen aquí cuando el socio pide su atención en PikaFit."}
        </p>
      ) : (
        <ul className={estilos.lista}>
          {pendientes.map((atencion) => {
            const activa = atencion.codigo === elegida;
            return (
              <li key={atencion.codigo} className={`${estilos.fila} ${activa ? estilos.activa : ""}`}>
                <span className={estilos.avatar} aria-hidden="true">
                  {atencion.socio ? iniciales(atencion.socio.nombre_completo) : "?"}
                </span>
                <span className={estilos.datos}>
                  <span className={estilos.nombre}>{atencion.socio?.nombre_completo ?? "Socio eliminado"}</span>
                  <span className={estilos.detalle}>
                    {atencion.socio ? `DNI ${atencion.socio.dni} · ` : ""}
                    {horaDe(atencion.creada_en)}
                  </span>
                  {atencion.habilitado === false ? (
                    <span className={estilos.aviso}>Sin membresía en curso</span>
                  ) : (
                    // Ya se le generó un QR y venció: hay que generarle otro
                    atencion.qr_generado &&
                    !atencion.qr_vigente_hasta &&
                    !activa && <span className={estilos.aviso}>QR vencido</span>
                  )}
                </span>
                <button
                  type="button"
                  className={estilos.generar}
                  onClick={() => onElegir(atencion)}
                  disabled={activa}
                  aria-label={`Generar QR para ${atencion.socio?.nombre_completo ?? "el socio"}`}
                >
                  <IconoEscanear tamano={16} />
                  {activa ? "En atención" : atencion.qr_generado ? "Generar nuevo QR" : "Generar QR"}
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
