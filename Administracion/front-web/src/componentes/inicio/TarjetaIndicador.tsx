import type { ComponentType, CSSProperties } from "react";
import { GrupoAvatares } from "@/componentes/ui/GrupoAvatares";
import type { PropsIcono } from "@/componentes/ui/Iconos";
import { NumeroAnimado } from "@/componentes/ui/NumeroAnimado";
import type { PersonasTarjeta } from "@/tipos/personas";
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
  /** Quiénes forman el número: van en círculos arriba a la derecha, en lugar de la minigráfica. */
  personas?: (PersonasTarjeta & { etiqueta: string }) | null;
  retraso?: number;
}

/** Círculos visibles antes del "+N". */
const CIRCULOS = 3;

const NUMERO = new Intl.NumberFormat("es-PE");

/**
 * Número principal de una pantalla: arriba el ícono y la minigráfica (o las personas que lo forman); debajo el título,
 * el número y la variación. El número tiene el mismo tamaño en todas las tarjetas de una fila y se ajusta al ancho de
 * la tarjeta, no a la cantidad de dígitos.
 */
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
  personas,
  retraso = 0,
}: Props) {
  const sube = (variacion ?? 0) >= 0;

  return (
    <article
      className={`${estilos.tarjeta} anim-entrar-arriba`}
      style={{ "--retraso": `${retraso}ms` } as CSSProperties}
    >
      <div className={estilos.cabecera}>
        <span className={estilos.icono}>
          <Icono tamano={26} />
        </span>
        {valor !== null && (
          <span className={estilos.visual}>
            {personas ? (
              <GrupoAvatares
                personas={personas.lista.map((persona) => ({
                  clave: persona.identificador,
                  nombre: persona.nombre,
                  detalle: persona.detalle,
                }))}
                total={personas.total}
                maximo={CIRCULOS}
                etiqueta={personas.etiqueta}
                vacio=""
              />
            ) : (
              <Minigrafica valores={serie} />
            )}
          </span>
        )}
      </div>
      <h2 className={estilos.titulo}>{titulo}</h2>

      {valor === null ? (
        <>
          <p className={`${estilos.valor} ${estilos.valorVacio}`} aria-label="Sin datos">
            —
          </p>
          <p className={estilos.pie}>{vacio}</p>
        </>
      ) : (
        <>
          <p className={estilos.valor} title={textoValor ?? NUMERO.format(valor)}>
            {/* El número sube al cargar; el texto armado por el back (ej. soles) se muestra tal cual */}
            {textoValor ?? <NumeroAnimado valor={valor} />}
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
        </>
      )}
    </article>
  );
}
