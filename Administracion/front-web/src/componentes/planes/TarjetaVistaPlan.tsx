import { IconoCheck, IconoPlanes } from "@/componentes/ui/Iconos";
import type { TemaPlan } from "@/tipos/planes";
import estilos from "./TarjetaVistaPlan.module.css";

export interface DatosTarjeta {
  nombre: string;
  descripcion: string;
  precio_texto: string;
  periodo_texto: string;
  beneficios: readonly string[];
  tema: TemaPlan;
  insignia: string;
  nota: string;
  /** Imagen de fondo (guardada o la vista previa de la nueva). */
  fondo: string | null;
  icono: string | null;
}

interface Props {
  plan: DatosTarjeta;
  /** Para la lista que ve el socio: la tarjeta ocupa todo el ancho disponible. */
  className?: string;
}

/**
 * Tarjeta del plan como la ve el socio en PikaFit (web y app): insignia, "Plan" + nombre, lema, icono, precio por periodo,
 * beneficios con check y nota al pie. Solo informa: el plan se asigna en Socios.
 */
export function TarjetaVistaPlan({ plan, className = "" }: Props) {
  return (
    <article className={`${estilos.tarjeta} ${estilos[plan.tema] ?? ""} ${className}`}>
      {plan.fondo && (
        <>
          <img className={estilos.fondo} src={plan.fondo} alt="" />
          <span className={estilos.velo} aria-hidden="true" />
        </>
      )}
      <div className={estilos.contenido}>
        {plan.insignia && <span className={estilos.insignia}>{plan.insignia}</span>}
        <header className={estilos.cabecera}>
          <div className={estilos.titulos}>
            <span className={estilos.antes}>Plan</span>
            <h3 className={estilos.nombre}>{plan.nombre || "Nombre del plan"}</h3>
            {plan.descripcion && <p className={estilos.lema}>{plan.descripcion}</p>}
          </div>
          <span className={estilos.icono} aria-hidden="true">
            {plan.icono ? <img src={plan.icono} alt="" /> : <IconoPlanes tamano={40} />}
          </span>
        </header>

        <p className={estilos.precio}>
          <strong>{plan.precio_texto || "S/ 0.00"}</strong>
          <span>/ {plan.periodo_texto || "mes"}</span>
        </p>

        {plan.beneficios.length > 0 && (
          <ul className={estilos.beneficios}>
            {plan.beneficios.map((beneficio) => (
              <li key={beneficio}>
                <span className={estilos.check} aria-hidden="true">
                  <IconoCheck tamano={12} />
                </span>
                {beneficio}
              </li>
            ))}
          </ul>
        )}

        {plan.nota && <p className={estilos.nota}>{plan.nota}</p>}
      </div>
    </article>
  );
}
