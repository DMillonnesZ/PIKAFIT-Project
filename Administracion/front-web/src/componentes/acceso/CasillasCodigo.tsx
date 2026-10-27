import { useEffect, useRef, useState, type ClipboardEvent, type KeyboardEvent } from "react";
import estilos from "./CasillasCodigo.module.css";

interface Props {
  /** Dígitos escritos hasta ahora, seguidos y sin huecos (ej. "123"). */
  valor: string;
  onCambiar: (valor: string) => void;
  largo?: number;
  /** Mensaje rojo debajo de las casillas; si hay mensaje, las casillas se ponen rojas. */
  error?: string;
  deshabilitado?: boolean;
  autoFocus?: boolean;
}

/**
 * Casillas del código de verificación (hijo presentacional: el código vive en el padre).
 * Avanzan solas, aceptan pegar el código completo, se manejan con flechas y Retroceso
 * y en el celular el teclado sugiere el código que llegó por correo.
 */
export function CasillasCodigo({
  valor,
  onCambiar,
  largo = 6,
  error,
  deshabilitado = false,
  autoFocus = false,
}: Props) {
  const casillas = useRef<(HTMLInputElement | null)[]>([]);
  // Último valor escrito, sin esperar a que React vuelva a dibujar: al saltar de casilla
  // el foco se mueve antes de que llegue el valor nuevo por props
  const ultimoValor = useRef(valor);
  const [saltando, setSaltando] = useState<number | null>(null);
  const digitos = Array.from({ length: largo }, (_, i) => valor[i] ?? "");

  // Si el padre cambia el valor (por ejemplo, lo vacía tras un error), se sincroniza
  useEffect(() => {
    ultimoValor.current = valor;
  }, [valor]);

  function cambiar(nuevo: string) {
    ultimoValor.current = nuevo;
    onCambiar(nuevo);
  }

  function enfocar(indice: number) {
    const casilla = casillas.current[Math.max(0, Math.min(largo - 1, indice))];
    casilla?.focus();
    casilla?.select();
  }

  /** Escribe uno o varios dígitos desde la casilla indicada (sin dejar huecos). */
  function escribir(indice: number, texto: string) {
    const nuevos = texto.replace(/\D/g, "");
    if (!nuevos) return;
    const actual = ultimoValor.current;
    const inicio = Math.min(indice, actual.length);
    const resultado = Array.from({ length: largo }, (_, i) => actual[i] ?? "");
    [...nuevos].forEach((digito, k) => {
      if (inicio + k < largo) resultado[inicio + k] = digito;
    });
    cambiar(resultado.join(""));
    setSaltando(Math.min(inicio + nuevos.length - 1, largo - 1));
    enfocar(inicio + nuevos.length);
  }

  /** Quita el dígito de la casilla y corre los siguientes hacia la izquierda. */
  function borrar(indice: number) {
    const actual = ultimoValor.current;
    cambiar(actual.slice(0, indice) + actual.slice(indice + 1));
  }

  function alCambiar(indice: number, texto: string) {
    const anterior = ultimoValor.current[indice] ?? "";
    let nuevos = texto.replace(/\D/g, "");
    if (!nuevos) {
      borrar(indice);
      return;
    }
    // Si la casilla ya tenía un dígito y el cursor no lo reemplazó, se toma solo el nuevo
    if (anterior && nuevos.length === 2) {
      nuevos = nuevos.startsWith(anterior) ? nuevos.slice(1) : nuevos.slice(0, 1);
    }
    escribir(indice, nuevos);
  }

  function alTecla(indice: number, evento: KeyboardEvent<HTMLInputElement>) {
    if (evento.key === "Backspace") {
      evento.preventDefault();
      if (ultimoValor.current[indice]) {
        borrar(indice);
      } else if (indice > 0) {
        borrar(indice - 1);
        enfocar(indice - 1);
      }
    } else if (evento.key === "ArrowLeft") {
      evento.preventDefault();
      enfocar(indice - 1);
    } else if (evento.key === "ArrowRight") {
      evento.preventDefault();
      enfocar(Math.min(indice + 1, ultimoValor.current.length));
    }
  }

  function alPegar(indice: number, evento: ClipboardEvent<HTMLInputElement>) {
    evento.preventDefault();
    escribir(indice, evento.clipboardData.getData("text"));
  }

  // No se puede saltar casillas: el foco va a la primera vacía
  function alEnfocar(indice: number) {
    const escritos = ultimoValor.current.length;
    if (indice > escritos) enfocar(escritos);
    else casillas.current[indice]?.select();
  }

  return (
    <div className={estilos.grupo}>
      <div
        className={`${estilos.casillas} ${error ? estilos.conError : ""}`}
        role="group"
        aria-label="Código de verificación"
        aria-describedby={error ? "error-codigo" : undefined}
      >
        {digitos.map((digito, i) => (
          <input
            key={i}
            ref={(elemento) => {
              casillas.current[i] = elemento;
            }}
            className={`${estilos.casilla} ${digito ? estilos.llena : ""} ${saltando === i ? "anim-saltito" : ""}`}
            type="text"
            inputMode="numeric"
            pattern="[0-9]*"
            maxLength={largo}
            autoComplete={i === 0 ? "one-time-code" : "off"}
            aria-label={`Dígito ${i + 1} de ${largo}`}
            aria-invalid={error ? true : undefined}
            value={digito}
            disabled={deshabilitado}
            autoFocus={autoFocus && i === 0}
            onChange={(e) => alCambiar(i, e.target.value)}
            onKeyDown={(e) => alTecla(i, e)}
            onPaste={(e) => alPegar(i, e)}
            onFocus={() => alEnfocar(i)}
            onAnimationEnd={() => setSaltando(null)}
          />
        ))}
      </div>
      {error && (
        <p id="error-codigo" className={`${estilos.error} anim-entrar-arriba`}>
          {error}
        </p>
      )}
    </div>
  );
}
