import { useEffect, useRef, useState } from "react";

/** Chrome corta las lecturas largas de sus voces en línea: con ellas se lee por frases de hasta este largo. */
const LARGO_FRASE = 220;
/** Un poco más rápido que lo normal: suena más natural. */
const VELOCIDAD = 1.15;
const OPCIONES = 3;
const CLAVE_VOZ = "pikafit.socios.coach.voz";
const PRUEBA = "¡Hola! Así suena esta voz.";
/** Clave de la prueba de voz: no es ningún mensaje del chat. */
const CLAVE_PRUEBA = -2;
const LATINAS = ["es-pe", "es-419", "es-us", "es-mx", "es-co", "es-ar", "es-cl"];
const PAISES: Record<string, string> = {
  "es-es": "España",
  "es-us": "Estados Unidos",
  "es-mx": "México",
  "es-419": "Latinoamérica",
  "es-pe": "Perú",
  "es-co": "Colombia",
  "es-ar": "Argentina",
  "es-cl": "Chile",
};

export interface OpcionVoz {
  nombre: string;
  etiqueta: string;
}

/** Divide el texto en frases cortas, sin las viñetas ni los asteriscos que no se leen. */
function limpiar(texto: string): string {
  return texto.replace(/[•*#_]/g, " ").replace(/[ \t]+/g, " ").trim();
}

function frases(texto: string): string[] {
  const partes = texto.match(/[^.!?¡¿\n]+[.!?]*|[¡¿][^.!?\n]+[.!?]*/g) ?? [];
  const resultado: string[] = [];
  for (const parte of partes.map((frase) => frase.trim()).filter(Boolean)) {
    const ultima = resultado.at(-1);
    if (ultima && ultima.length + parte.length < LARGO_FRASE) resultado[resultado.length - 1] = `${ultima} ${parte}`;
    else resultado.push(parte);
  }
  return resultado;
}

/** Las voces naturales (en línea) suenan más fluidas que las del sistema; luego las latinoamericanas. */
function puntaje(voz: SpeechSynthesisVoice): number {
  const nombre = voz.name.toLowerCase();
  const calidad = nombre.includes("natural") || nombre.includes("online") ? 3 : nombre.includes("google") ? 2 : 1;
  return calidad + (LATINAS.includes(voz.lang.toLowerCase().replace("_", "-")) ? 0.5 : 0);
}

/** Las mejores voces en español del navegador. */
function mejoresVoces(): SpeechSynthesisVoice[] {
  return window.speechSynthesis
    .getVoices()
    .filter((voz) => voz.lang.toLowerCase().startsWith("es"))
    .sort((una, otra) => puntaje(otra) - puntaje(una))
    .slice(0, OPCIONES);
}

/** "Microsoft Dalia Online (Natural) - Spanish (Mexico)" → "Dalia"; "Google español de Estados Unidos" → "Estados Unidos". */
function etiqueta(voz: SpeechSynthesisVoice, indice: number): string {
  const corto =
    voz.name
      .split(" - ")[0]
      .replace(/microsoft|google|online|\(natural\)|desktop/gi, "")
      .trim()
      .replace(/^español( de)?/i, "")
      .trim() || PAISES[voz.lang.toLowerCase().replace("_", "-")] || "";
  const nombre = corto ? corto.charAt(0).toUpperCase() + corto.slice(1) : "";
  return nombre ? `Voz ${indice + 1} · ${nombre}` : `Voz ${indice + 1}`;
}

function vozGuardada(): string {
  try {
    return localStorage.getItem(CLAVE_VOZ) ?? "";
  } catch {
    return "";
  }
}

/**
 * Lee en voz alta las respuestas del coach con una de las mejores voces en español del navegador (el socio elige entre
 * tres). `leyendo` es la clave del mensaje que suena.
 */
export function useVoz() {
  const disponible = typeof window !== "undefined" && "speechSynthesis" in window;
  const [voces, setVoces] = useState<SpeechSynthesisVoice[]>([]);
  const [elegida, setElegida] = useState(vozGuardada);
  const [leyendo, setLeyendo] = useState<number | null>(null);
  const turno = useRef(0);
  const voz = voces.find((candidata) => candidata.name === elegida) ?? voces[0];

  useEffect(() => {
    if (!disponible) return;
    // Las voces cargan después de abrir la página
    const cargar = () => setVoces(mejoresVoces());
    cargar();
    window.speechSynthesis.addEventListener("voiceschanged", cargar);
    return () => {
      window.speechSynthesis.removeEventListener("voiceschanged", cargar);
      window.speechSynthesis.cancel();
    };
  }, [disponible]);

  function callar() {
    turno.current += 1;
    if (disponible) window.speechSynthesis.cancel();
    setLeyendo(null);
  }

  function leer(texto: string, clave: number, con: SpeechSynthesisVoice | undefined = voz) {
    if (!disponible) return;
    callar();
    const miTurno = turno.current;
    const limpio = limpiar(texto);
    // Las voces del sistema leen todo de corrido; las en línea, por frases para que no se corten
    const partes = con?.localService ? [limpio].filter(Boolean) : frases(limpio);
    partes.forEach((parte, indice) => {
      const lectura = new SpeechSynthesisUtterance(parte);
      lectura.lang = con?.lang ?? "es-PE";
      lectura.rate = VELOCIDAD;
      if (con) lectura.voice = con;
      if (indice === partes.length - 1) {
        lectura.onend = () => {
          if (turno.current === miTurno) setLeyendo(null);
        };
      }
      lectura.onerror = () => {
        if (turno.current === miTurno) setLeyendo(null);
      };
      window.speechSynthesis.speak(lectura);
    });
    if (partes.length > 0) setLeyendo(clave);
  }

  /** Cambia la voz, la recuerda en este navegador y la deja escuchar. */
  function elegir(nombre: string) {
    setElegida(nombre);
    try {
      localStorage.setItem(CLAVE_VOZ, nombre);
    } catch {
      // Sin almacenamiento: vale mientras la pantalla esté abierta
    }
    leer(PRUEBA, CLAVE_PRUEBA, voces.find((candidata) => candidata.name === nombre));
  }

  const opciones: OpcionVoz[] = voces.map((candidata, indice) => ({
    nombre: candidata.name,
    etiqueta: etiqueta(candidata, indice),
  }));

  return { disponible, leyendo, leer, callar, opciones, voz: voz?.name ?? "", elegir };
}
