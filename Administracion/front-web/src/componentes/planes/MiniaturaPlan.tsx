import { IconoPlanes } from "@/componentes/ui/Iconos";
import { TEMAS_PLAN } from "@/constantes/planes";
import type { Plan } from "@/tipos/planes";

interface Props {
  plan: Pick<Plan, "nombre" | "foto_url" | "icono_url" | "tema">;
  className: string;
  /** Clase del recuadro sin imagen (borde punteado). */
  claseVacia: string;
  tamanoIcono: number;
}

/** Imagen chica del plan: su icono sobre el color de la tarjeta, o la imagen de fondo, o un icono genérico. */
export function MiniaturaPlan({ plan, className, claseVacia, tamanoIcono }: Props) {
  if (plan.icono_url) {
    const color = TEMAS_PLAN.find((tema) => tema.valor === plan.tema)?.muestra ?? "#f3f5f9";
    return (
      <span className={className} style={{ display: "grid", placeItems: "center", background: color }} aria-hidden="true">
        <img src={plan.icono_url} alt="" loading="lazy" style={{ width: "62%", height: "62%", objectFit: "contain" }} />
      </span>
    );
  }
  if (plan.foto_url) return <img className={className} src={plan.foto_url} alt="" loading="lazy" />;
  return (
    <span className={`${className} ${claseVacia}`} aria-hidden="true">
      <IconoPlanes tamano={tamanoIcono} />
    </span>
  );
}
