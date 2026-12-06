import { useConteo } from "@/hooks/useConteo";

interface Props {
  valor: number;
  /** Cómo se escribe el número (separadores, %, etc.). */
  formato?: (valor: number) => string;
}

const NUMERO = new Intl.NumberFormat("es-PE");

/**
 * Número que sube hasta su valor al cargar. Los lectores de pantalla leen solo el valor final (el que cambia queda
 * oculto para ellos).
 */
export function NumeroAnimado({ valor, formato = (numero) => NUMERO.format(numero) }: Props) {
  const actual = useConteo(valor);
  return (
    <>
      <span aria-hidden="true">{formato(actual)}</span>
      <span className="solo-lectores">{formato(valor)}</span>
    </>
  );
}
