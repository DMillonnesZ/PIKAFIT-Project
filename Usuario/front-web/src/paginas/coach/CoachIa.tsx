import {
  useEffect,
  useRef,
  useState,
  type ChangeEvent,
  type DragEvent,
  type FormEvent,
  type KeyboardEvent,
  type ReactNode,
} from "react";
import agenteCoach from "@/assets/imagenes/coach/agente-coach.webp";
import { Alerta } from "@/componentes/ui/Alerta";
import {
  IconoAltavoz,
  IconoCerrar,
  IconoCheck,
  IconoChevron,
  IconoClip,
  IconoCoach,
  IconoMas,
  IconoDocumento,
  IconoEnviar,
  IconoInfo,
  IconoMicrofono,
  IconoSubir,
} from "@/componentes/ui/Iconos";
import { useAltoDisponible } from "@/hooks/useAltoDisponible";
import { useGrabadora } from "@/hooks/useGrabadora";
import { useSesion } from "@/hooks/useSesion";
import { useVoz } from "@/hooks/useVoz";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { iaServicio } from "@/servicios/iaServicio";
import type { MensajeCoach } from "@/tipos/ia";
import estilos from "./CoachIa.module.css";

/** Lo que el back acepta por pregunta y cuántos mensajes recientes se le envían como contexto. */
const LARGO_MAXIMO = 1000;
const MENSAJES_DE_CONTEXTO = 20;
const CLAVE_CONVERSACION = "pikafit.socios.coach";

/** Lo que se puede adjuntar por mensaje (el back revisa lo mismo). */
const MAXIMO_ADJUNTOS = 3;
const MAXIMO_MB = 4;
const TIPOS_ADJUNTO = ["image/jpeg", "image/png", "image/webp", "application/pdf"];
const MAXIMO_AUDIO_SEGUNDOS = 60;
/** El chat nunca se achica más que esto: en pantallas muy bajas la página hace scroll. */
const ALTO_MINIMO_CHAT = 340;
/** Clave del saludo para la voz: no es ningún mensaje guardado. */
const CLAVE_SALUDO = -1;

/** Los tres modelos gratuitos de Gemini que puede elegir (el back acepta solo estos). */
const MODELOS = [
  { valor: "rapido", nombre: "Rápido", descripcion: "Para el día a día" },
  { valor: "equilibrado", nombre: "Equilibrado", descripcion: "Respuestas más completas" },
  { valor: "profundo", nombre: "Profundo", descripcion: "Análisis más detallado" },
] as const;
type Modelo = (typeof MODELOS)[number]["valor"];
const CLAVE_MODELO = "pikafit.socios.coach.modelo";

function modeloGuardado(): Modelo {
  try {
    const guardado = localStorage.getItem(CLAVE_MODELO);
    return MODELOS.find((opcion) => opcion.valor === guardado)?.valor ?? "rapido";
  } catch {
    return "rapido";
  }
}

const SUGERENCIAS = [
  "¿Qué desayuno antes de entrenar?",
  "Ideas de almuerzo alto en proteína",
  "¿Qué ceno si quiero bajar de peso?",
];

/** Iniciales del socio para su avatar: "Carla María" + "Rojas" → "CR". */
function iniciales(nombres: string, apellidos: string): string {
  return `${nombres.trim().charAt(0)}${apellidos.trim().charAt(0)}`.toUpperCase() || "?";
}

function minutos(segundos: number): string {
  return `${Math.floor(segundos / 60)}:${String(segundos % 60).padStart(2, "0")}`;
}

/** Un mensaje con el avatar de quien lo escribe: las iniciales del socio a la derecha, el logo del coach a la izquierda. */
function Burbuja({ rol, avatar, children, etiqueta, accion }: {
  rol: MensajeCoach["rol"];
  avatar: string;
  children: ReactNode;
  etiqueta?: string;
  accion?: ReactNode;
}) {
  const delSocio = rol === "socio";
  return (
    <div className={`${estilos.fila} ${delSocio ? estilos.filaSocio : ""} anim-entrar-arriba`}>
      <span className={`${estilos.avatar} ${delSocio ? estilos.avatarSocio : estilos.avatarCoach}`} aria-hidden="true">
        {delSocio ? avatar : <img src={agenteCoach} alt="" width={38} height={38} />}
      </span>
      <div className={`${estilos.mensaje} ${delSocio ? estilos.socio : estilos.coach}`} aria-label={etiqueta}>
        <span className="solo-lectores">{delSocio ? "Tú: " : "Coach IA: "}</span>
        {children}
      </div>
      {accion}
    </div>
  );
}

/** Escuchar (o callar) un mensaje del coach; mientras suena muestra tres puntos que saltan. */
function BotonEscuchar({ sonando, alTocar }: { sonando: boolean; alTocar: () => void }) {
  return (
    <button
      type="button"
      className={`${estilos.escuchar} ${sonando ? estilos.escuchando : ""}`}
      onClick={alTocar}
      aria-label={sonando ? "Dejar de escuchar" : "Escuchar la respuesta"}
      title={sonando ? "Dejar de escuchar" : "Escuchar"}
    >
      {sonando ? (
        <span className={estilos.ondas} aria-hidden="true">
          <span />
          <span />
          <span />
        </span>
      ) : (
        <IconoAltavoz tamano={16} />
      )}
    </button>
  );
}

/** Lo que envió el socio: sus archivos, la marca de que lo dictó por voz y su texto. */
function ContenidoSocio({ mensaje }: { mensaje: MensajeCoach }) {
  return (
    <>
      {mensaje.adjuntos && mensaje.adjuntos.length > 0 && (
        <ul className={estilos.archivos}>
          {mensaje.adjuntos.map((nombre, indice) => (
            <li key={indice}>
              <IconoDocumento tamano={14} />
              <span>{nombre}</span>
            </li>
          ))}
        </ul>
      )}
      {mensaje.audio && (
        <span className={estilos.etiquetaAudio}>
          <IconoMicrofono tamano={14} />
          Por voz
        </span>
      )}
      {mensaje.texto && <span className={estilos.texto}>{mensaje.texto}</span>}
    </>
  );
}

/** El motivo concreto que da el servidor (por ejemplo, el de un archivo) en vez del aviso general. */
function motivo(causa: unknown): string {
  const error = ErrorApi.desde(causa);
  return Object.values(error.errores)[0]?.[0] ?? error.message;
}

function conversacionGuardada(clave: string): MensajeCoach[] {
  try {
    const guardada: unknown = JSON.parse(sessionStorage.getItem(clave) ?? "[]");
    return Array.isArray(guardada) ? (guardada as MensajeCoach[]) : [];
  } catch {
    return [];
  }
}

/** Revisa los archivos elegidos: devuelve los que se pueden enviar o el motivo por el que no. */
function revisarAdjuntos(actuales: File[], nuevos: File[]): File[] | string {
  const todos = [...actuales, ...nuevos];
  if (todos.length > MAXIMO_ADJUNTOS) return `Adjunta como máximo ${MAXIMO_ADJUNTOS} archivos por mensaje.`;
  const otroTipo = nuevos.find((archivo) => !TIPOS_ADJUNTO.includes(archivo.type));
  if (otroTipo) return `«${otroTipo.name}» no es una foto (JPG, PNG o WebP) ni un PDF.`;
  const pesado = nuevos.find((archivo) => archivo.size > MAXIMO_MB * 1024 * 1024);
  if (pesado) return `«${pesado.name}» pesa más de ${MAXIMO_MB} MB.`;
  return todos;
}

/**
 * Coach IA de nutrición: el socio escribe o le habla, puede mostrarle fotos de su comida o PDF, y la IA responde según
 * su objetivo y los cuidados de sus resultados (en voz alta si le habló). La conversación vive en esta pestaña.
 */
export function CoachIa() {
  const { socio } = useSesion();
  const clave = `${CLAVE_CONVERSACION}.${socio?.identificador ?? ""}`;
  const [mensajes, setMensajes] = useState<MensajeCoach[]>(() => conversacionGuardada(clave));
  const [texto, setTexto] = useState("");
  const [pendientes, setPendientes] = useState<File[]>([]);
  const [pensando, setPensando] = useState(false);
  const [error, setError] = useState("");
  const [arrastrando, setArrastrando] = useState(false);
  // Menú abierto: el del + o el de los modelos
  const [menu, setMenu] = useState<"mas" | "modelo" | null>(null);
  const opciones = useRef<HTMLDivElement>(null);
  const opcionesModelo = useRef<HTMLDivElement>(null);
  const [modelo, setModelo] = useState<Modelo>(modeloGuardado);
  const elegido = MODELOS.find((opcion) => opcion.valor === modelo) ?? MODELOS[0];
  // El coach saluda en voz alta al abrir una conversación nueva
  const saludoPendiente = useRef(mensajes.length === 0);
  const lista = useRef<HTMLDivElement>(null);
  // dragenter y dragleave saltan al pasar por cada hijo: se cuenta para saber cuándo sale del chat
  const entradas = useRef(0);
  const selector = useRef<HTMLInputElement>(null);
  const { ref: chat, alto } = useAltoDisponible<HTMLElement>(ALTO_MINIMO_CHAT);
  const voz = useVoz();
  const [transcribiendo, setTranscribiendo] = useState(false);
  // Si el mensaje lo dictó por voz, en el chat se marca así
  const [porVoz, setPorVoz] = useState(false);
  const caja = useRef<HTMLTextAreaElement>(null);
  const avatar = socio ? iniciales(socio.nombres, socio.apellidos) : "?";
  const ocupado = pensando || transcribiendo;
  const puedeEnviar = !ocupado && (texto.trim().length > 0 || pendientes.length > 0);
  const saludo =
    `¡Hola${socio ? `, ${socio.nombres.split(" ")[0]}` : ""}! Soy tu coach de nutrición. Cuéntame qué quieres ` +
    "comer o qué objetivo tienes y te propongo ideas que cuiden tu salud.";

  // Saluda cuando ya cargó su voz. Si el navegador aún no deja hablar (recién abrió la página), espera su primer toque
  useEffect(() => {
    if (!saludoPendiente.current || mensajes.length > 0 || !voz.disponible || !voz.voz) return;
    const saludar = () => {
      saludoPendiente.current = false;
      voz.leer(saludo, CLAVE_SALUDO);
    };
    if (navigator.userActivation?.hasBeenActive ?? true) {
      saludar();
      return;
    }
    window.addEventListener("pointerdown", saludar, { once: true });
    window.addEventListener("keydown", saludar, { once: true });
    return () => {
      window.removeEventListener("pointerdown", saludar);
      window.removeEventListener("keydown", saludar);
    };
  }, [mensajes.length, voz, saludo]);

  // Los menús se cierran al tocar fuera o con Escape
  useEffect(() => {
    if (!menu) return;
    const fuera = (evento: PointerEvent) => {
      const contenedor = menu === "mas" ? opciones.current : opcionesModelo.current;
      if (!contenedor?.contains(evento.target as Node)) setMenu(null);
    };
    const escape = (evento: globalThis.KeyboardEvent) => {
      if (evento.key === "Escape") setMenu(null);
    };
    document.addEventListener("pointerdown", fuera);
    document.addEventListener("keydown", escape);
    return () => {
      document.removeEventListener("pointerdown", fuera);
      document.removeEventListener("keydown", escape);
    };
  }, [menu]);

  useEffect(() => {
    try {
      sessionStorage.setItem(clave, JSON.stringify(mensajes));
    } catch {
      // Sin almacenamiento: la conversación dura mientras la pantalla esté abierta
    }
    const contenedor = lista.current;
    contenedor?.scrollTo({ top: contenedor.scrollHeight, behavior: "smooth" });
  }, [clave, mensajes, pensando]);

  /** Lo que dictó queda escrito en su caja (al final de lo que ya tenía) para que lo revise y lo envíe. */
  async function dictar(audio: Blob) {
    setError("");
    setTranscribiendo(true);
    try {
      const dicho = await iaServicio.transcribir(audio);
      setTexto((actual) => [actual.trim(), dicho].filter(Boolean).join(" ").slice(0, LARGO_MAXIMO));
      setPorVoz(true);
    } catch (causa) {
      setError(motivo(causa));
    } finally {
      setTranscribiendo(false);
    }
  }

  const grabadora = useGrabadora(MAXIMO_AUDIO_SEGUNDOS, (audio) => void dictar(audio));

  // Al terminar de dictar, la caja queda lista para seguir escribiendo o enviar
  useEffect(() => {
    if (!transcribiendo && porVoz) caja.current?.focus();
  }, [transcribiendo, porVoz]);

  async function enviar(pregunta: string) {
    const limpia = pregunta.trim().slice(0, LARGO_MAXIMO);
    const adjuntos = pendientes;
    if (ocupado || (!limpia && adjuntos.length === 0)) return;
    const hablado = porVoz && limpia.length > 0;
    voz.callar();
    const propio: MensajeCoach = {
      rol: "socio",
      texto: limpia,
      ...(adjuntos.length > 0 && { adjuntos: adjuntos.map((archivo) => archivo.name) }),
      ...(hablado && { audio: true }),
    };
    const anteriores = mensajes;
    const conversacion = [...anteriores, propio];
    setMensajes(conversacion);
    setTexto("");
    setPendientes([]);
    setPorVoz(false);
    setError("");
    setPensando(true);
    try {
      const respuesta = await iaServicio.preguntar(conversacion.slice(-MENSAJES_DE_CONTEXTO), { adjuntos, modelo });
      const final: MensajeCoach[] = [...conversacion, { rol: "coach", texto: respuesta }];
      setMensajes(final);
      // El coach siempre responde también en voz alta
      voz.leer(respuesta, final.length - 1);
    } catch (causa) {
      // El mensaje vuelve a la caja para que lo reintente
      setMensajes(anteriores);
      setTexto(limpia);
      setPendientes(adjuntos);
      setPorVoz(hablado);
      setError(motivo(causa));
    } finally {
      setPensando(false);
    }
  }

  // Mientras graba, la flecha termina el dictado y deja el texto en la caja (no lo envía)
  function alEnviar(evento: FormEvent) {
    evento.preventDefault();
    if (grabadora.grabando) grabadora.detener(true);
    else void enviar(texto);
  }

  function alEscribir(valor: string) {
    setTexto(valor);
    if (!valor.trim()) setPorVoz(false);
  }

  // Enter envía; Shift + Enter hace un salto de línea
  function alPresionar(evento: KeyboardEvent<HTMLTextAreaElement>) {
    if (evento.key === "Enter" && !evento.shiftKey) {
      evento.preventDefault();
      void enviar(texto);
    }
  }

  function agregar(archivos: File[]) {
    if (archivos.length === 0) return;
    const revision = revisarAdjuntos(pendientes, archivos);
    if (typeof revision === "string") {
      setError(revision);
      return;
    }
    setError("");
    setPendientes(revision);
  }

  function alElegir(evento: ChangeEvent<HTMLInputElement>) {
    agregar(Array.from(evento.target.files ?? []));
    evento.target.value = "";
  }

  // Arrastrar fotos o PDF sobre el chat
  const puedeSoltar = !ocupado && !grabadora.grabando;

  function conArchivos(evento: DragEvent) {
    return evento.dataTransfer.types.includes("Files");
  }

  function alEntrar(evento: DragEvent) {
    if (!conArchivos(evento)) return;
    evento.preventDefault();
    entradas.current += 1;
    setArrastrando(true);
  }

  function alSalir(evento: DragEvent) {
    if (!conArchivos(evento)) return;
    entradas.current = Math.max(0, entradas.current - 1);
    if (entradas.current === 0) setArrastrando(false);
  }

  function alPasar(evento: DragEvent) {
    if (!conArchivos(evento)) return;
    evento.preventDefault();
    evento.dataTransfer.dropEffect = puedeSoltar ? "copy" : "none";
  }

  function alSoltar(evento: DragEvent) {
    if (!conArchivos(evento)) return;
    evento.preventDefault();
    entradas.current = 0;
    setArrastrando(false);
    if (puedeSoltar) agregar(Array.from(evento.dataTransfer.files));
  }

  function quitar(indice: number) {
    setPendientes((actuales) => actuales.filter((_, posicion) => posicion !== indice));
  }

  function nuevaConversacion() {
    setMenu(null);
    voz.callar();
    saludoPendiente.current = true;
    setMensajes([]);
    setPendientes([]);
    setError("");
  }

  function adjuntar() {
    setMenu(null);
    selector.current?.click();
  }

  function elegirModelo(valor: Modelo) {
    setModelo(valor);
    setMenu(null);
    try {
      localStorage.setItem(CLAVE_MODELO, valor);
    } catch {
      // Sin almacenamiento: vale mientras la pantalla esté abierta
    }
  }

  const aviso = error || grabadora.error;

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <header>
        <p className={estilos.antetitulo}>Nutrición</p>
        <h1 className={estilos.titulo}>Coach IA</h1>
        <p className={estilos.descripcion}>
          Escríbele o háblale y muéstrale fotos de tu comida: te responde según tu objetivo y tus cuidados de salud.
        </p>
      </header>

      <section
        ref={chat}
        className={estilos.chat}
        style={{ height: alto }}
        aria-label="Conversación con el Coach IA"
        onDragEnter={alEntrar}
        onDragLeave={alSalir}
        onDragOver={alPasar}
        onDrop={alSoltar}
      >
        {arrastrando && (
          <div className={`${estilos.soltar} ${puedeSoltar ? "" : estilos.soltarBloqueado}`} aria-hidden="true">
            <IconoSubir tamano={30} />
            <strong>{puedeSoltar ? "Suelta aquí tus fotos o PDF" : "Espera la respuesta del coach"}</strong>
            {puedeSoltar && <span>Hasta {MAXIMO_ADJUNTOS} archivos de {MAXIMO_MB} MB</span>}
          </div>
        )}
        <div ref={lista} className={estilos.mensajes} aria-live="polite">
          <Burbuja
            rol="coach"
            avatar={avatar}
            accion={
              voz.disponible && (
                <BotonEscuchar
                  sonando={voz.leyendo === CLAVE_SALUDO}
                  alTocar={() => (voz.leyendo === CLAVE_SALUDO ? voz.callar() : voz.leer(saludo, CLAVE_SALUDO))}
                />
              )
            }
          >
            <span className={estilos.texto}>{saludo}</span>
          </Burbuja>
          {mensajes.map((mensaje, indice) => {
            if (mensaje.rol === "socio") {
              return (
                <Burbuja key={indice} rol="socio" avatar={avatar}>
                  <ContenidoSocio mensaje={mensaje} />
                </Burbuja>
              );
            }
            const sonando = voz.leyendo === indice;
            return (
              <Burbuja
                key={indice}
                rol="coach"
                avatar={avatar}
                accion={
                  voz.disponible && (
                    <BotonEscuchar
                      sonando={sonando}
                      alTocar={() => (sonando ? voz.callar() : voz.leer(mensaje.texto, indice))}
                    />
                  )
                }
              >
                <span className={estilos.texto}>{mensaje.texto}</span>
              </Burbuja>
            );
          })}
          {pensando && (
            <Burbuja rol="coach" avatar={avatar} etiqueta="El coach está respondiendo">
              <span className={estilos.pensando} aria-hidden="true">
                <span />
                <span />
                <span />
              </span>
            </Burbuja>
          )}
        </div>

        {mensajes.length === 0 && !pensando && (
          <div className={estilos.sugerencias}>
            {SUGERENCIAS.map((sugerencia) => (
              <button key={sugerencia} type="button" onClick={() => void enviar(sugerencia)}>
                {sugerencia}
              </button>
            ))}
          </div>
        )}

        {aviso && <Alerta>{aviso}</Alerta>}

        {pendientes.length > 0 && (
          <ul className={estilos.pendientes} aria-label="Archivos para enviar">
            {pendientes.map((archivo, indice) => (
              <li key={`${archivo.name}-${indice}`}>
                <IconoDocumento tamano={14} />
                <span>{archivo.name}</span>
                <button type="button" onClick={() => quitar(indice)} aria-label={`Quitar ${archivo.name}`}>
                  <IconoCerrar tamano={12} />
                </button>
              </li>
            ))}
          </ul>
        )}

        <form className={estilos.formulario} onSubmit={alEnviar}>
          <input
            ref={selector}
            type="file"
            accept={TIPOS_ADJUNTO.join(",")}
            multiple
            hidden
            onChange={alElegir}
          />
          {/* Una sola barra: +, el texto (o la voz mientras dicta), el micrófono, el modelo y enviar */}
          <div className={`${estilos.barra} ${grabadora.grabando ? estilos.barraGrabando : ""}`}>
            <div ref={opciones} className={estilos.mas}>
              <button
                type="button"
                className={`${estilos.boton} ${menu === "mas" ? estilos.masAbierto : ""}`}
                onClick={() => setMenu((abierto) => (abierto === "mas" ? null : "mas"))}
                disabled={grabadora.grabando}
                aria-label="Más opciones"
                aria-expanded={menu === "mas"}
                aria-haspopup="menu"
              >
                <IconoMas tamano={20} />
              </button>
              {menu === "mas" && (
                <div className={`${estilos.menu} anim-entrar-arriba`} role="menu">
                  <button
                    type="button"
                    role="menuitem"
                    onClick={adjuntar}
                    disabled={ocupado || pendientes.length >= MAXIMO_ADJUNTOS}
                  >
                    <IconoClip tamano={18} />
                    <span>
                      Subir foto o PDF
                      <small>
                        Hasta {MAXIMO_ADJUNTOS} de {MAXIMO_MB} MB
                      </small>
                    </span>
                  </button>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={nuevaConversacion}
                    disabled={pensando || mensajes.length === 0}
                  >
                    <IconoCoach tamano={18} />
                    <span>Nueva conversación</span>
                  </button>
                </div>
              )}
            </div>

            {grabadora.grabando ? (
              <>
                <span className="solo-lectores" role="status">
                  Te escucho
                </span>
                {/* Línea de puntos que se levanta con la voz */}
                <span className={estilos.linea} aria-hidden="true">
                  {grabadora.niveles.map((nivel, indice) => (
                    <span
                      key={indice}
                      className={nivel > 0.15 ? estilos.puntoActivo : undefined}
                      style={{ transform: `scaleY(${1 + nivel * 6})` }}
                    />
                  ))}
                </span>
                <span className={estilos.tiempo}>{minutos(grabadora.segundos)}</span>
                <button
                  type="button"
                  className={`${estilos.boton} ${estilos.detener}`}
                  onClick={() => grabadora.detener(false)}
                  aria-label="Descartar el audio"
                  title="Descartar"
                >
                  <span className={estilos.cuadro} aria-hidden="true" />
                </button>
              </>
            ) : (
              <>
                <textarea
                  ref={caja}
                  value={texto}
                  onChange={(evento) => alEscribir(evento.target.value)}
                  onKeyDown={alPresionar}
                  maxLength={LARGO_MAXIMO}
                  rows={1}
                  placeholder={transcribiendo ? "Escribiendo lo que dijiste…" : "Pregúntale al coach…"}
                  aria-label="Tu pregunta para el coach"
                  disabled={ocupado}
                />
                {/* Micrófono: dictar. Mientras el coach habla muestra tres puntos y al tocarlo se calla */}
                {voz.leyendo !== null ? (
                  <button
                    type="button"
                    className={`${estilos.boton} ${estilos.hablando}`}
                    onClick={voz.callar}
                    aria-label="Callar al coach"
                    title="Callar al coach"
                  >
                    <span className={estilos.ondas} aria-hidden="true">
                      <span />
                      <span />
                      <span />
                    </span>
                  </button>
                ) : (
                  <button
                    type="button"
                    className={estilos.boton}
                    onClick={() => void grabadora.iniciar()}
                    disabled={ocupado}
                    aria-label="Dictar por voz"
                    title={`Dicta hasta ${MAXIMO_AUDIO_SEGUNDOS / 60} minuto`}
                  >
                    <IconoMicrofono tamano={19} />
                  </button>
                )}

                {/* Modelo de la IA: tres gratuitos */}
                <div ref={opcionesModelo} className={estilos.modelo}>
                  <button
                    type="button"
                    className={estilos.chipModelo}
                    onClick={() => setMenu((abierto) => (abierto === "modelo" ? null : "modelo"))}
                    aria-label={`Modelo: ${elegido.nombre}`}
                    aria-expanded={menu === "modelo"}
                    aria-haspopup="menu"
                  >
                    {elegido.nombre}
                    <span className={`${estilos.chevron} ${menu === "modelo" ? estilos.chevronAbierto : ""}`}>
                      <IconoChevron tamano={14} />
                    </span>
                  </button>
                  {menu === "modelo" && (
                    <div className={`${estilos.menu} ${estilos.menuDerecha} anim-entrar-arriba`} role="menu">
                      {MODELOS.map((opcion) => (
                        <button
                          key={opcion.valor}
                          type="button"
                          role="menuitemradio"
                          aria-checked={opcion.valor === modelo}
                          onClick={() => elegirModelo(opcion.valor)}
                        >
                          <span className={estilos.marca} aria-hidden="true">
                            {opcion.valor === modelo && <IconoCheck tamano={16} />}
                          </span>
                          <span>
                            {opcion.nombre}
                            <small>{opcion.descripcion}</small>
                          </span>
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              </>
            )}

            {/* Enviar: mientras espera la respuesta (o el texto de lo dictado) la flecha es un círculo que gira */}
            <button
              type="submit"
              className={`${estilos.enviar} ${ocupado ? estilos.enviando : ""}`}
              disabled={!grabadora.grabando && !puedeEnviar}
              aria-label={ocupado ? "Esperando la respuesta" : grabadora.grabando ? "Terminar de dictar" : "Enviar"}
              title={grabadora.grabando ? "Terminar de dictar" : "Enviar"}
            >
              {ocupado ? (
                <span className={estilos.circulo} aria-hidden="true" />
              ) : (
                <IconoEnviar tamano={18} />
              )}
            </button>
          </div>
        </form>

        <div className={estilos.pie}>
          <p>
            <IconoInfo tamano={14} />
            Orienta, no reemplaza a tu médico ni a tu nutricionista.
          </p>
          {voz.opciones.length > 1 && (
            <label className={estilos.voz}>
              <IconoAltavoz tamano={14} />
              <span className="solo-lectores">Voz del coach</span>
              <select value={voz.voz} onChange={(evento) => voz.elegir(evento.target.value)}>
                {voz.opciones.map((opcion) => (
                  <option key={opcion.nombre} value={opcion.nombre}>
                    {opcion.etiqueta}
                  </option>
                ))}
              </select>
            </label>
          )}
        </div>
      </section>
    </div>
  );
}
