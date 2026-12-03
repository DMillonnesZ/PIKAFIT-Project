import { IconoTelefono } from "./Iconos";
import { CampoTexto, type PropsCampoTexto } from "./CampoTexto";

type PropsCampoTelefono = Omit<PropsCampoTexto, "tipo" | "prefijo" | "maxLength" | "inputMode" | "icono">;

/** Quita el +51 y todo lo que no sea número: "+51 987-654 321" → "987654321". */
function soloDigitos(texto: string): string {
  return texto.replace(/^\s*\+51/, "").replace(/\D/g, "").slice(0, 9);
}

/** Celular o fijo peruano: +51 fijo y 9 números, no deja escribir letras. */
export function CampoTelefono({ valor, onCambiar, ...resto }: PropsCampoTelefono) {
  return (
    <CampoTexto
      {...resto}
      valor={soloDigitos(valor)}
      onCambiar={(texto) => onCambiar(soloDigitos(texto))}
      icono={<IconoTelefono />}
      prefijo="+51"
      maxLength={9}
      inputMode="numeric"
      autoComplete={resto.autoComplete ?? "tel-national"}
    />
  );
}
