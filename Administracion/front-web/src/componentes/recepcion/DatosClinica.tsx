import { Link } from "react-router-dom";
import { IconoConfiguracion } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import type { Clinica } from "@/tipos/clinicas";
import { formatearTelefono } from "@/utils/sedes";
import estilos from "./DatosClinica.module.css";

interface Props {
  clinica: Clinica | null;
  /** El administrador de la clínica los cambia en Configuración; la recepción solo los consulta. */
  editable: boolean;
}

/** Datos de la clínica que el socio ve en PikaFit (web y app): dirección, teléfono, correo y horario. */
export function DatosClinica({ clinica, editable }: Props) {
  return (
    <section className={estilos.tarjeta}>
      <h2 className={estilos.titulo}>
        <IconoConfiguracion tamano={22} />
        Datos de la clínica
      </h2>
      {!clinica ? (
        <p className={estilos.ayuda}>Cargando…</p>
      ) : (
        <dl className={estilos.lista}>
          <Dato etiqueta="Nombre de la clínica" valor={clinica.nombre} ancho />
          <Dato etiqueta="Dirección" valor={[clinica.direccion, clinica.distrito].filter(Boolean).join(", ")} ancho />
          <Dato etiqueta="Teléfono" valor={clinica.telefono ? formatearTelefono(clinica.telefono) : ""} />
          <Dato etiqueta="Correo" valor={clinica.correo} />
          <Dato etiqueta="Horario de atención" valor={clinica.horario_resumen} ancho />
        </dl>
      )}
      {editable && (
        <Link to={RUTAS.miClinica} className={estilos.editar}>
          Editar contacto, horario y guía
        </Link>
      )}
    </section>
  );
}

function Dato({ etiqueta, valor, ancho = false }: { etiqueta: string; valor: string; ancho?: boolean }) {
  return (
    <div className={ancho ? estilos.ancho : undefined}>
      <dt>{etiqueta}</dt>
      <dd className={estilos.valor}>{valor || "—"}</dd>
    </div>
  );
}
