import { useEffect, useRef, useState, type ChangeEvent, type FormEvent, type ReactNode } from "react";
import { Alerta } from "@/componentes/ui/Alerta";
import { CampoContrasena } from "@/componentes/ui/CampoContrasena";
import {
  IconoBalanza,
  IconoCalendario,
  IconoCamara,
  IconoCandado,
  IconoCheck,
  IconoChevron,
  IconoDiana,
  IconoEscudo,
  IconoLapiz,
  IconoRegla,
  IconoTelefono,
  IconoUbicacion,
} from "@/componentes/ui/Iconos";
import { OBJETIVOS, textoObjetivo } from "@/constantes/objetivos";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { perfilServicio } from "@/servicios/perfilServicio";
import type { Objetivo } from "@/tipos/ia";
import type { Perfil as DatosPerfil } from "@/tipos/perfil";
import { reducirFoto } from "@/utils/fotoPerfil";
import { validarConfirmacion, validarContrasena, validarNuevaContrasena, validarTelefono } from "@/utils/validaciones";
import estilos from "./Perfil.module.css";

/** Cuánto se queda el check de "Guardado" antes de volver al botón. */
const DURACION_CHECK_MS = 2_200;
/** El círculo de cargando se ve al menos esto, aunque el servidor responda al instante. */
const CARGA_MINIMA_MS = 800;

const pausa = (ms: number) => new Promise((resolver) => window.setTimeout(resolver, ms));

type EstadoGuardado = "listo" | "guardando" | "guardado";

/** Lo editable del formulario, como texto de los campos. */
interface Formulario {
  telefono: string;
  fecha_nacimiento: string;
  peso_kg: string;
  altura_cm: string;
  objetivo: string;
  alergias: string;
}

function formularioDe(perfil: DatosPerfil): Formulario {
  return {
    telefono: soloNueveDigitos(perfil.telefono ?? ""),
    fecha_nacimiento: perfil.fecha_nacimiento ?? "",
    peso_kg: perfil.peso_kg?.toString() ?? "",
    altura_cm: perfil.altura_cm?.toString() ?? "",
    objetivo: perfil.objetivo ?? "",
    alergias: perfil.alergias ?? "",
  };
}

/** Lo que se revisa antes de enviar (el back revisa lo mismo y más). */
function revisar(formulario: Formulario): Partial<Record<keyof Formulario, string>> {
  const errores: Partial<Record<keyof Formulario, string>> = {};
  const telefono = validarTelefono(formulario.telefono);
  if (telefono) errores.telefono = telefono;
  const peso = Number(formulario.peso_kg);
  if (formulario.peso_kg && (Number.isNaN(peso) || peso < 25 || peso > 300)) {
    errores.peso_kg = "Ingresa tu peso en kilos (entre 25 y 300).";
  }
  const altura = Number(formulario.altura_cm);
  if (formulario.altura_cm && (!Number.isInteger(altura) || altura < 100 || altura > 250)) {
    errores.altura_cm = "Ingresa tu altura en centímetros (entre 100 y 250).";
  }
  return errores;
}

/** "+51 987-654 321" → "987654321": el +51 va fijo al lado y no se aceptan letras. */
function soloNueveDigitos(texto: string): string {
  return texto.replace(/^\s*\+51/, "").replace(/\D/g, "").slice(0, 9);
}

/** Peso mientras escribe: solo números y un decimal ("64,5" → "64.5"), hasta 3 cifras enteras. */
function soloPeso(texto: string): string {
  const [entero = "", ...resto] = texto.replace(",", ".").replace(/[^\d.]/g, "").split(".");
  const cifras = entero.slice(0, 3);
  return resto.length > 0 ? `${cifras}.${resto.join("").slice(0, 1)}` : cifras;
}

/** Clasificación de la OMS para el IMC. */
function clasificarImc(imc: number): string {
  if (imc < 18.5) return "Bajo peso";
  if (imc < 25) return "Normal";
  if (imc < 30) return "Sobrepeso";
  return "Obesidad";
}

/** Un campo del formulario con su título arriba y su ícono a la izquierda. */
function Campo({ etiqueta, icono, error, children }: {
  etiqueta: string;
  icono: ReactNode;
  error?: string;
  children: ReactNode;
}) {
  return (
    <label className={`${estilos.campo} ${error ? estilos.campoError : ""}`}>
      <span className={estilos.etiqueta}>{etiqueta}</span>
      <span className={estilos.control}>
        <span className={estilos.iconoCampo} aria-hidden="true">
          {icono}
        </span>
        {children}
      </span>
      {error && <span className={estilos.error}>{error}</span>}
    </label>
  );
}

/** Botón de guardar: se encoge en un círculo que gira mientras guarda y luego se abre con un check y "Guardado". */
function BotonGuardar({ estado, deshabilitado, children }: {
  estado: EstadoGuardado;
  deshabilitado?: boolean;
  children: ReactNode;
}) {
  return (
    <button
      type="submit"
      className={`${estilos.guardar} ${estilos[estado] ?? ""}`}
      disabled={deshabilitado || estado !== "listo"}
      aria-busy={estado === "guardando" || undefined}
      aria-label={estado === "guardando" ? "Guardando" : undefined}
    >
      {estado === "guardando" ? (
        <span className={estilos.girando} aria-hidden="true" />
      ) : estado === "guardado" ? (
        <>
          <svg className={estilos.check} viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">
            <path d="M5 12.5l4.5 4.5L19 7.5" pathLength={1} />
          </svg>
          <span role="status">Guardado</span>
        </>
      ) : (
        <>
          <span className={estilos.checkCirculo} aria-hidden="true">
            <IconoCheck tamano={12} />
          </span>
          <span>{children}</span>
        </>
      )}
    </button>
  );
}

/** Una ficha de la tarjeta (peso, altura, IMC, meta); el valor salta al cambiar. */
function Medida({ etiqueta, valor, unidad, detalle, texto = false }: {
  etiqueta: string;
  valor?: string;
  unidad?: string;
  detalle?: string;
  /** La meta es una palabra, no un número. */
  texto?: boolean;
}) {
  return (
    <div className={estilos.medida}>
      <dt>{etiqueta}</dt>
      <dd key={valor} className={`${texto ? estilos.medidaTexto : ""} anim-saltito`}>
        {valor ?? "—"}
        {valor && unidad && <small>{unidad}</small>}
      </dd>
      {detalle && <dd className={estilos.medidaDetalle}>{detalle}</dd>}
    </div>
  );
}

/** Muestra el check unos segundos y vuelve al estado normal. */
function useCheck(): [EstadoGuardado, (estado: EstadoGuardado) => void] {
  const [estado, setEstado] = useState<EstadoGuardado>("listo");
  const temporizador = useRef<number>(undefined);
  useEffect(() => () => window.clearTimeout(temporizador.current), []);
  function cambiar(nuevo: EstadoGuardado) {
    window.clearTimeout(temporizador.current);
    setEstado(nuevo);
    if (nuevo === "guardado") temporizador.current = window.setTimeout(() => setEstado("listo"), DURACION_CHECK_MS);
  }
  return [estado, cambiar];
}

/**
 * Perfil del socio. Nombres, correo, sede y membresía los registra el panel (solo se ven); él cambia su teléfono,
 * su ficha (nacimiento, peso, altura, objetivo y alergias, que la IA usa para cuidarlo), su foto y su contraseña.
 */
export function Perfil() {
  const [perfil, setPerfil] = useState<DatosPerfil | null>(null);
  const [error, setError] = useState("");

  const [formulario, setFormulario] = useState<Formulario | null>(null);
  const [intentado, setIntentado] = useState(false);
  const [erroresBack, setErroresBack] = useState<ErrorApi | null>(null);
  const [guardado, setGuardado] = useCheck();

  const selectorFoto = useRef<HTMLInputElement>(null);
  const [subiendoFoto, setSubiendoFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState("");
  const [fotoLista, setFotoLista] = useCheck();

  const [cambiandoContrasena, setCambiandoContrasena] = useState(false);
  const [actual, setActual] = useState("");
  const [nueva, setNueva] = useState("");
  const [confirmacion, setConfirmacion] = useState("");
  const [verActual, setVerActual] = useState(false);
  const [verNueva, setVerNueva] = useState(false);
  const [verConfirmacion, setVerConfirmacion] = useState(false);
  const [intentadoContrasena, setIntentadoContrasena] = useState(false);
  const [erroresContrasena, setErroresContrasena] = useState<ErrorApi | null>(null);
  const [contrasenaLista, setContrasenaLista] = useCheck();

  useEffect(() => {
    const controlador = new AbortController();
    perfilServicio
      .obtener({ signal: controlador.signal })
      .then((datos) => {
        setPerfil(datos);
        setFormulario(formularioDe(datos));
      })
      .catch((causa: unknown) => {
        if (!esCancelacion(causa)) setError(ErrorApi.desde(causa).message);
      });
    return () => controlador.abort();
  }, []);

  if (!perfil || !formulario) {
    return (
      <div className={`${estilos.pagina} anim-pagina-entrar`}>
        <Encabezado />
        {error ? <Alerta>{error}</Alerta> : <p className={estilos.cargando}>Cargando tu perfil…</p>}
      </div>
    );
  }

  const revision = intentado ? revisar(formulario) : {};
  const errorDe = (campo: keyof Formulario) => revision[campo] ?? erroresBack?.errorDe(campo);
  const cambiado = JSON.stringify(formulario) !== JSON.stringify(formularioDe(perfil));
  const errorGeneral =
    erroresBack && Object.keys(erroresBack.errores).length === 0 ? erroresBack.message : "";

  function cambiar(campo: keyof Formulario, valor: string) {
    setFormulario((actual) => (actual ? { ...actual, [campo]: valor } : actual));
    setErroresBack(null);
  }

  async function guardar(evento: FormEvent) {
    evento.preventDefault();
    if (!formulario) return;
    setIntentado(true);
    if (Object.keys(revisar(formulario)).length > 0) return;
    setGuardado("guardando");
    setErroresBack(null);
    try {
      const [nuevo] = await Promise.all([perfilServicio.guardar({
        telefono: formulario.telefono.trim(),
        fecha_nacimiento: formulario.fecha_nacimiento || null,
        peso_kg: formulario.peso_kg ? Number(formulario.peso_kg) : null,
        altura_cm: formulario.altura_cm ? Number(formulario.altura_cm) : null,
        objetivo: (formulario.objetivo || null) as Objetivo | null,
        alergias: formulario.alergias.trim() || null,
      }), pausa(CARGA_MINIMA_MS)]);
      setPerfil(nuevo);
      setFormulario(formularioDe(nuevo));
      setIntentado(false);
      setGuardado("guardado");
    } catch (causa) {
      setErroresBack(ErrorApi.desde(causa));
      setGuardado("listo");
    }
  }

  async function elegirFoto(evento: ChangeEvent<HTMLInputElement>) {
    const archivo = evento.target.files?.[0];
    evento.target.value = "";
    if (!archivo) return;
    setErrorFoto("");
    if (!archivo.type.startsWith("image/")) {
      setErrorFoto("Elige una foto (JPG, PNG o WebP).");
      return;
    }
    setSubiendoFoto(true);
    try {
      setPerfil(await perfilServicio.subirFoto(await reducirFoto(archivo)));
      setFotoLista("guardado");
    } catch (causa) {
      const fallo = ErrorApi.desde(causa);
      setErrorFoto(fallo.errorDe("foto") ?? (fallo.status ? fallo.message : "No se pudo leer esa foto. Prueba con otra."));
    } finally {
      setSubiendoFoto(false);
    }
  }

  async function quitarFoto() {
    setErrorFoto("");
    setSubiendoFoto(true);
    try {
      setPerfil(await perfilServicio.quitarFoto());
    } catch (causa) {
      setErrorFoto(ErrorApi.desde(causa).message);
    } finally {
      setSubiendoFoto(false);
    }
  }

  function cerrarContrasena() {
    setCambiandoContrasena(false);
    setActual("");
    setNueva("");
    setConfirmacion("");
    setIntentadoContrasena(false);
    setErroresContrasena(null);
  }

  const errorActual =
    (intentadoContrasena ? validarContrasena(actual) : undefined) ?? erroresContrasena?.errorDe("actual");
  const errorNueva =
    (intentadoContrasena ? validarNuevaContrasena(nueva) : undefined) ?? erroresContrasena?.errores.nueva?.join(" ");
  const errorConfirmacion = intentadoContrasena ? validarConfirmacion(confirmacion, nueva) : undefined;
  const errorGeneralContrasena =
    erroresContrasena && !erroresContrasena.errorDe("actual") && !erroresContrasena.errorDe("nueva")
      ? erroresContrasena.message
      : "";

  async function guardarContrasena(evento: FormEvent) {
    evento.preventDefault();
    setIntentadoContrasena(true);
    setErroresContrasena(null);
    if (validarContrasena(actual) || validarNuevaContrasena(nueva) || validarConfirmacion(confirmacion, nueva)) {
      return;
    }
    setContrasenaLista("guardando");
    try {
      await Promise.all([perfilServicio.cambiarContrasena({ actual, nueva }), pausa(CARGA_MINIMA_MS)]);
      setContrasenaLista("guardado");
      // El check se ve un momento antes de cerrar el formulario
      window.setTimeout(cerrarContrasena, DURACION_CHECK_MS);
    } catch (causa) {
      setErroresContrasena(ErrorApi.desde(causa));
      setContrasenaLista("listo");
    }
  }

  const iniciales = `${perfil.nombres.charAt(0)}${perfil.apellidos.charAt(0)}`.toUpperCase();
  const membresia = perfil.membresia;

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <Encabezado />

      <div className={estilos.rejilla}>
        {/* Tarjeta del socio: foto, nombre, plan y sus medidas */}
        <section className={`${estilos.tarjeta} anim-entrar-arriba`} aria-label="Tu tarjeta de socio">
          <div className={`${estilos.avatar} ${subiendoFoto ? estilos.avatarCargando : ""}`}>
            {perfil.foto_url ? (
              <img key={perfil.foto_url.length} src={perfil.foto_url} alt="Tu foto" className="anim-enfocar-foto" />
            ) : (
              <span aria-hidden="true">{iniciales}</span>
            )}
            {fotoLista === "guardado" ? (
              <span className={estilos.avatarCheck} aria-hidden="true">
                <IconoCheck tamano={18} />
              </span>
            ) : (
              <button
                type="button"
                className={estilos.avatarEditar}
                onClick={() => selectorFoto.current?.click()}
                disabled={subiendoFoto}
                aria-label="Cambiar foto"
              >
                <IconoLapiz tamano={16} />
              </button>
            )}
          </div>
          <input ref={selectorFoto} type="file" accept="image/jpeg,image/png,image/webp" hidden onChange={elegirFoto} />
          <div className={estilos.accionesFoto}>
            <button
              type="button"
              className={estilos.botonFoto}
              onClick={() => selectorFoto.current?.click()}
              disabled={subiendoFoto}
            >
              <IconoCamara tamano={16} />
              {subiendoFoto ? "Subiendo…" : "Cambiar foto"}
            </button>
            {perfil.foto_url && !subiendoFoto && (
              <button type="button" className={estilos.quitarFoto} onClick={() => void quitarFoto()}>
                Quitar
              </button>
            )}
          </div>
          {errorFoto && <p className={estilos.error}>{errorFoto}</p>}

          <h2 className={estilos.nombre}>
            {perfil.nombres} {perfil.apellidos}
          </h2>
          <p className={estilos.correo}>{perfil.correo}</p>
          {membresia?.plan && (
            <span className={`${estilos.plan} ${membresia.vigente ? "" : estilos.planVencido}`}>
              Plan {membresia.plan} • {membresia.vigente ? "Activo" : "Vencido"}
            </span>
          )}
          {perfil.sede && (
            <span className={estilos.sede}>
              <IconoUbicacion tamano={14} />
              {perfil.sede.nombre}
            </span>
          )}

          <dl className={estilos.medidas}>
            <Medida etiqueta="Peso" valor={perfil.peso_kg?.toString()} unidad="kg" />
            <Medida etiqueta="Altura" valor={perfil.altura_cm?.toString()} unidad="cm" />
            <Medida
              etiqueta="IMC"
              valor={perfil.imc?.toFixed(1)}
              detalle={perfil.imc ? clasificarImc(perfil.imc) : undefined}
            />
            <Medida etiqueta="Meta" valor={textoObjetivo(perfil.objetivo)} texto />
          </dl>
        </section>

        <div className={estilos.columna}>
          {/* Lo que él completa (nombre, correo y sede los registra el panel y están en la tarjeta) */}
          <form className={`${estilos.bloque} anim-entrar-arriba`} onSubmit={guardar} noValidate>
            <div>
              <h2 className={estilos.tituloBloque}>Mis datos</h2>
              <p className={estilos.ayuda}>Se llenan con los datos de tus resultados; completa o corrige lo que falte.</p>
            </div>
            <div className={estilos.campos}>
              <Campo etiqueta="Teléfono" icono={<IconoTelefono />} error={errorDe("telefono")}>
                <span className={estilos.prefijo} aria-hidden="true">+51</span>
                <input
                  className={estilos.conPrefijo}
                  type="tel"
                  inputMode="numeric"
                  autoComplete="tel-national"
                  placeholder="987654321"
                  maxLength={9}
                  value={formulario.telefono}
                  onChange={(evento) => cambiar("telefono", soloNueveDigitos(evento.target.value))}
                />
              </Campo>
              <Campo etiqueta="Fecha de nacimiento" icono={<IconoCalendario />} error={errorDe("fecha_nacimiento")}>
                <input
                  type="date"
                  value={formulario.fecha_nacimiento}
                  max={new Date().toISOString().slice(0, 10)}
                  onChange={(evento) => cambiar("fecha_nacimiento", evento.target.value)}
                />
              </Campo>
              <Campo etiqueta="Peso (kg)" icono={<IconoBalanza />} error={errorDe("peso_kg")}>
                <input
                  inputMode="decimal"
                  placeholder="64"
                  value={formulario.peso_kg}
                  onChange={(evento) => cambiar("peso_kg", soloPeso(evento.target.value))}
                />
              </Campo>
              <Campo etiqueta="Altura (cm)" icono={<IconoRegla />} error={errorDe("altura_cm")}>
                <input
                  inputMode="numeric"
                  placeholder="168"
                  value={formulario.altura_cm}
                  onChange={(evento) => cambiar("altura_cm", evento.target.value.replace(/\D/g, "").slice(0, 3))}
                />
              </Campo>
              <Campo etiqueta="Objetivo principal" icono={<IconoDiana />} error={errorDe("objetivo")}>
                <select value={formulario.objetivo} onChange={(evento) => cambiar("objetivo", evento.target.value)}>
                  <option value="">Elige tu objetivo</option>
                  {OBJETIVOS.map((opcion) => (
                    <option key={opcion.valor} value={opcion.valor}>
                      {opcion.texto}
                    </option>
                  ))}
                </select>
                <span className={estilos.flechaSelector} aria-hidden="true">
                  <IconoChevron tamano={16} />
                </span>
              </Campo>
              <Campo etiqueta="Alergias o restricciones" icono={<IconoEscudo />} error={errorDe("alergias")}>
                <input
                  maxLength={300}
                  placeholder="Ninguna"
                  value={formulario.alergias}
                  onChange={(evento) => cambiar("alergias", evento.target.value)}
                />
              </Campo>
            </div>

            {errorGeneral && <Alerta>{errorGeneral}</Alerta>}

            <div className={estilos.pie}>
              <BotonGuardar estado={guardado} deshabilitado={!cambiado && guardado === "listo"}>
                Guardar cambios
              </BotonGuardar>
            </div>
          </form>

          {/* Contraseña */}
          <section className={`${estilos.bloque} anim-entrar-arriba`} aria-labelledby="perfil-contrasena">
            <div className={estilos.filaContrasena}>
              <span className={estilos.iconoContrasena} aria-hidden="true">
                <IconoCandado tamano={20} />
              </span>
              <div className={estilos.textoContrasena}>
                <h2 id="perfil-contrasena" className={estilos.tituloBloque}>
                  Contraseña
                </h2>
                <p className={estilos.ayuda}>Actualiza tu contraseña para mantener tu cuenta segura.</p>
              </div>
              {!cambiandoContrasena && (
                <button type="button" className={estilos.cambiar} onClick={() => setCambiandoContrasena(true)}>
                  Cambiar
                </button>
              )}
            </div>
            {cambiandoContrasena && (
              <form className={`${estilos.formularioContrasena} anim-entrar-arriba`} onSubmit={guardarContrasena} noValidate>
                {errorGeneralContrasena && <Alerta>{errorGeneralContrasena}</Alerta>}
                <CampoContrasena
                  etiqueta="Contraseña actual"
                  valor={actual}
                  onCambiar={(valor) => {
                    setActual(valor);
                    setErroresContrasena(null);
                  }}
                  visible={verActual}
                  onAlternarVisible={() => setVerActual((visible) => !visible)}
                  autoComplete="current-password"
                  autoFocus
                  error={errorActual}
                />
                <CampoContrasena
                  etiqueta="Nueva contraseña"
                  pista="Mínimo 8 caracteres, no solo números"
                  valor={nueva}
                  onCambiar={(valor) => {
                    setNueva(valor);
                    setErroresContrasena(null);
                  }}
                  visible={verNueva}
                  onAlternarVisible={() => setVerNueva((visible) => !visible)}
                  autoComplete="new-password"
                  error={errorNueva}
                />
                <CampoContrasena
                  etiqueta="Confirmar contraseña"
                  pista="Vuelve a escribir la nueva contraseña"
                  valor={confirmacion}
                  onCambiar={setConfirmacion}
                  visible={verConfirmacion}
                  onAlternarVisible={() => setVerConfirmacion((visible) => !visible)}
                  autoComplete="new-password"
                  error={errorConfirmacion}
                />
                <div className={estilos.pie}>
                  <button
                    type="button"
                    className={estilos.cancelar}
                    onClick={cerrarContrasena}
                    disabled={contrasenaLista !== "listo"}
                  >
                    Cancelar
                  </button>
                  <BotonGuardar estado={contrasenaLista}>Cambiar contraseña</BotonGuardar>
                </div>
              </form>
            )}
          </section>
        </div>
      </div>
    </div>
  );
}

function Encabezado() {
  return (
    <header>
      <p className={estilos.antetitulo}>Tu cuenta</p>
      <h1 className={estilos.titulo}>Mi perfil</h1>
    </header>
  );
}
