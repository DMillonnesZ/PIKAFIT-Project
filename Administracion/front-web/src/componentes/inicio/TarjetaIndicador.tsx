import type { ComponentType, CSSProperties } from "react";
import type { PropsIcono } from "@/componentes/ui/Iconos";
import { Minigrafica } from "./Minigrafica";
import estilos from "./TarjetaIndicador.module.css";

interface Props {
  titulo: string;
  Icono: ComponentType<PropsIcono>;
  /** null: el módulo aún no existe y la tarjeta se muestra vacía. */
  valor: number | null;
  /** % frente al mes anterior (positivo sube, negativo baja). */
  variacion?: number | null;
  serie?: readonly number[];
  /** Línea gris bajo el número (ej. "89% de los socios"). */
  detalle?: string;
  /** Texto de la tarjeta vacía. */
  vacio: string;
  /** Texto del número ya armado por el back (ej. "S/ 48,750.00"); sin él se muestra el número con separadores. */
  textoValor?: string;
  /** Contra qué se compara la variación (en Reportes: "vs. periodo anterior"). */
  comparacion?: string;
  retraso?: number;
}

const NUMERO = new Intl.NumberFormat("es-PE");

/** Número principal de Inicio: total, variación frente al mes anterior y minigráfica. */
export function TarjetaIndicador({
  titulo,
  Icono,
  valor,
  variacion = null,
  serie = [],
  detalle,
  vacio,
  textoValor,
  comparacion = "vs. mes anterior",
  retraso = 0,
}: Props) {
  const sube = (variacion ?? 0) >= 0;

  return (
    <article
      className={`${estilos.tarjeta} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
    >
      <span className={estilos.icono}>
        <Icono tamano={26} />
      </span>
      <h2 className={estilos.titulo}>{titulo}</h2>

      {valor === null ? (
        <>
          <p className={estilos.valorVacio} aria-label="Sin datos">
            —
          </p>
          <p className={estilos.pie}>{vacio}</p>
        </>
      ) : (
        <div className={estilos.inferior}>
          <div>
            <p className={`${estilos.valor} ${textoValor ? estilos.valorTexto : ""}`}>
              {textoValor ?? NUMERO.format(valor)}
            </p>
            {variacion !== null && (
              <p className={estilos.pie}>
                <span className={sube ? estilos.sube : estilos.baja}>
                  {sube ? "↑" : "↓"} {Math.abs(variacion)}%
                </span>{" "}
                {comparacion}
              </p>
            )}
            {detalle && <p className={estilos.pie}>{detalle}</p>}
          </div>
          <Minigrafica valores={serie} />
        </div>
      )}
    </article>
  );
}
