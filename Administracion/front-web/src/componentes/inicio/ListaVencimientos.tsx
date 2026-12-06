import { Link } from "react-router-dom";
import { IconoReloj } from "@/componentes/ui/Iconos";
import { RUTAS } from "@/rutas/rutas";
import type { Vencimiento } from "@/tipos/panel";
import { EstadoVacio } from "./EstadoVacio";
import estilos from "./ListasInicio.module.css";

function cuandoVence(dias: number): string {
  if (dias <= 0) return "Vence hoy";
  return dias === 1 ? "Vence mañana" : `Vence en ${dias} días`;
}

/** Socios cuyo plan vence pronto (el aviso previo al vencimiento); "Ver" abre su detalle en Socios. */
export function ListaVencimientos({ vencimientos, vacio }: { vencimientos: readonly Vencimiento[] | null; vacio: string }) {
  if (!vencimientos || vencimientos.length === 0) return <EstadoVacio Icono={IconoReloj} texto={vacio} />;

  return (
    <ul className={estilos.lista}>
      {vencimientos.map((vencimiento) => (
        <li key={vencimiento.identificador} className={estilos.fila}>
          <span className={estilos.icono}>
            <IconoReloj tamano={22} />
          </span>
          <span className={estilos.texto}>
            <strong className={estilos.titulo}>{vencimiento.socio}</strong>
            <span className={estilos.detalle}>
              {vencimiento.plan} • {cuandoVence(vencimiento.dias_restantes)}
            </span>
          </span>
          <Link
            className={estilos.boton}
            to={`${RUTAS.socios}?socio=${encodeURIComponent(vencimiento.identificador)}`}
            aria-label={`Ver a ${vencimiento.socio}`}
          >
            Ver
          </Link>
        </li>
      ))}
    </ul>
  );
}
