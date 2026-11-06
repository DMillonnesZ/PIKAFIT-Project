import { useState, type FormEvent } from "react";
import { CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { SelectorFoto } from "@/componentes/sedes/SelectorFoto";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { maquinasServicio } from "@/servicios/maquinasServicio";
import type {
  EstadoMaquina,
  ImpactoMaquina,
  Maquina,
  Opcion,
  OpcionCatalogo,
  PeticionEditarMaquina,
  ResumenMaquinas,
} from "@/tipos/maquinas";
import type { Sede } from "@/tipos/sedes";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { AgregarOpcion } from "./AgregarOpcion";
import estilos from "./FormularioMaquina.module.css";
import { SelectorGrupos } from "./SelectorGrupos";

interface Props {
  /** Sin máquina: alta. Con máquina: edición. */
  maquina?: Maquina;
  opciones: ResumenMaquinas["opciones"];
  /** Sedes activas para elegir; null: administrador de sede (el back usa la suya). */
  sedes: readonly Sede[] | null;
  /** Nombre de la sede del administrador de sede, solo para mostrarla. */
  sedePropia?: string;
  /** Administración general: puede agregar categorías y grupos al catálogo desde aquí. */
  puedeAgregarOpciones: boolean;
  /** Cada vez que el back confirma un paso (datos, foto, opción nueva), para actualizar la pantalla. */
  onActualizado: () => void;
  onGuardado: (maquina: Maquina, creada: boolean) => void;
  onCerrar: () => void;
}

const ERRORES_DE_CAMPO = new Set(["DATOS_INVALIDOS", "DATO_DUPLICADO"]);

interface Campos {
  nombre: string;
  codigo_equipo: string;
  numero_serie: string;
  marca: string;
  categoria: string;
  grupo_principal: string;
  grupos_secundarios: string[];
  impacto: ImpactoMaquina | "";
  sede: string;
  estado: EstadoMaquina;
}
type Errores = Partial<Record<keyof Campos, string>>;

function camposDe(maquina: Maquina | undefined, sedes: readonly Sede[] | null): Campos {
  return {
    nombre: maquina?.nombre ?? "",
    codigo_equipo: maquina?.codigo_equipo ?? "",
    numero_serie: maquina?.numero_serie ?? "",
    marca: maquina?.marca ?? "",
    categoria: maquina?.categoria?.identificador ?? "",
    grupo_principal: maquina?.grupo_principal?.identificador ?? "",
    grupos_secundarios: maquina?.grupos_secundarios.map((grupo) => grupo.identificador) ?? [],
    impacto: maquina?.impacto ?? "",
    sede: maquina?.sede?.identificador ?? (sedes?.length === 1 ? sedes[0].identificador : ""),
    estado: maquina?.estado ?? "operativa",
  };
}

/** Solo lo obligatorio: el formato, los duplicados y el catálogo los valida el back. */
function validar(campos: Campos, eligeSede: boolean): Errores {
  const errores: Errores = {
    nombre: campos.nombre.trim() ? undefined : "Ingresa el nombre de la máquina.",
    codigo_equipo: campos.codigo_equipo.trim() ? undefined : "Ingresa el código de la máquina.",
    numero_serie: campos.numero_serie.trim() ? undefined : "Ingresa el número de serie.",
    categoria: campos.categoria ? undefined : "Elige la categoría.",
    grupo_principal: campos.grupo_principal ? undefined : "Elige el grupo muscular principal.",
    impacto: campos.impacto ? undefined : "Elige el nivel de impacto.",
    sede: eligeSede && !campos.sede ? "Elige la sede." : undefined,
  };
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje)) as Errores;
}

/** Solo lo que cambió respecto de la máquina guardada. */
function cambios(campos: Campos, maquina: Maquina, eligeSede: boolean): PeticionEditarMaquina {
  const resultado: PeticionEditarMaquina = {};
  for (const clave of ["nombre", "codigo_equipo", "numero_serie", "marca"] as const) {
    if (campos[clave].trim() !== maquina[clave]) resultado[clave] = campos[clave].trim();
  }
  if (campos.categoria !== maquina.categoria?.identificador) resultado.categoria = campos.categoria;
  if (campos.grupo_principal !== maquina.grupo_principal?.identificador) {
    resultado.grupo_principal = campos.grupo_principal;
  }
  const secundarios = maquina.grupos_secundarios.map((grupo) => grupo.identificador);
  if (campos.grupos_secundarios.join() !== secundarios.join()) resultado.grupos_secundarios = campos.grupos_secundarios;
  if (campos.impacto && campos.impacto !== maquina.impacto) resultado.impacto = campos.impacto;
  if (eligeSede && campos.sede !== maquina.sede?.identificador) resultado.sede = campos.sede;
  return resultado;
}

/** Las opciones activas del catálogo, más las que la máquina ya tenía aunque se hayan desactivado. */
function ofrecidas(lista: readonly Opcion[], agregadas: readonly Opcion[], actuales: readonly string[]): Opcion[] {
  return [...lista, ...agregadas.filter((nueva) => !lista.some((opcion) => opcion.valor === nueva.valor))].filter(
    (opcion) => opcion.activa !== false || actuales.includes(opcion.valor),
  );
}

const comoOpcion = (opcion: OpcionCatalogo): Opcion => ({
  valor: opcion.identificador,
  texto: opcion.nombre,
  descripcion: opcion.descripcion,
  activa: true,
});

/**
 * Panel para registrar o editar una máquina: datos y foto, clasificación (categoría, grupo principal, los que además
 * trabaja e impacto: lo que usa la IA para armar rutinas) y sede. Se guarda por pasos (datos → foto). El back valida,
 * asigna la sede y crea el QR. La administración general puede agregar al catálogo una categoría o grupo que falte.
 */
export function FormularioMaquina({
  maquina,
  opciones,
  sedes,
  sedePropia,
  puedeAgregarOpciones,
  onActualizado,
  onGuardado,
  onCerrar,
}: Props) {
  const [base, setBase] = useState<Maquina | undefined>(maquina);
  const [campos, setCampos] = useState<Campos>(() => camposDe(maquina, sedes));
  const [categoriasNuevas, setCategoriasNuevas] = useState<Opcion[]>([]);
  const [gruposNuevos, setGruposNuevos] = useState<Opcion[]>([]);
  const [fotoNueva, setFotoNueva] = useState<{ archivo: File; vista: string } | null>(null);
  const [quitarFoto, setQuitarFoto] = useState(false);
  const [errorFoto, setErrorFoto] = useState<string>();
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const editando = maquina !== undefined;
  const eligeSede = sedes !== null;

  const erroresFront = intentado ? validar(campos, eligeSede) : {};
  const errorDe = (campo: keyof Campos) => erroresFront[campo] ?? error?.errorDe(campo);
  const mostrarAlerta = error !== null && !ERRORES_DE_CAMPO.has(error.codigo) && !error.errorDe("foto");

  const actuales = camposDe(maquina, sedes);
  const categorias = ofrecidas(opciones.categorias, categoriasNuevas, [actuales.categoria]);
  const grupos = ofrecidas(opciones.grupos_musculares, gruposNuevos, [
    actuales.grupo_principal,
    ...actuales.grupos_secundarios,
  ]);
  const secundariosPosibles = grupos.filter((grupo) => grupo.valor !== campos.grupo_principal);
  const impacto = opciones.impactos.find((opcion) => opcion.valor === campos.impacto);

  function cambiar(nuevos: Partial<Campos>) {
    setCampos((actuales) => ({ ...actuales, ...nuevos }));
    if (error && ERRORES_DE_CAMPO.has(error.codigo)) setError(null);
  }

  async function guardar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (guardando) return;
    setIntentado(true);
    if (Object.keys(validar(campos, eligeSede)).length || errorFoto || !campos.impacto) return;

    setGuardando(true);
    setError(null);
    let actual = base;
    const confirmar = (nueva: Maquina) => {
      actual = nueva;
      setBase(nueva);
      onActualizado();
    };
    try {
      if (!actual) {
        const { sede, estado, impacto: nivel, ...datos } = campos;
        confirmar(
          await maquinasServicio.crear({
            ...datos,
            impacto: nivel as ImpactoMaquina,
            estado,
            ...(eligeSede ? { sede } : {}),
          }),
        );
      } else {
        const datosCambiados = cambios(campos, actual, eligeSede);
        if (Object.keys(datosCambiados).length) {
          confirmar(await maquinasServicio.editar(actual.identificador, datosCambiados));
        }
      }
      if (!actual) return;
      if (fotoNueva) {
        confirmar(await maquinasServicio.subirFoto(actual.identificador, fotoNueva.archivo));
        setFotoNueva(null);
      } else if (quitarFoto && actual.foto_url) {
        confirmar(await maquinasServicio.quitarFoto(actual.identificador));
        setQuitarFoto(false);
      }
      onGuardado(actual, !editando);
    } catch (e) {
      const errorApi = ErrorApi.desde(e);
      setError(errorApi);
      if (errorApi.errorDe("foto")) setErrorFoto(errorApi.errorDe("foto"));
    } finally {
      setGuardando(false);
    }
  }

  const textoBoton = guardando
    ? "Guardando…"
    : editando
      ? "Guardar cambios"
      : base
        ? "Terminar de guardar"
        : "Registrar máquina";

  return (
    <PanelLateral
      titulo={editando ? "Editar máquina" : "Nueva máquina"}
      descripcion={editando ? undefined : "Al registrarla se genera su código QR para que el socio la escanee."}
      bloqueado={guardando}
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar} deshabilitado={guardando}>
            Cancelar
          </Boton>
          <Boton tipo="submit" tamano="compacto" cargando={guardando} formulario="formulario-maquina">
            {textoBoton}
          </Boton>
        </>
      }
    >
      <form id="formulario-maquina" className={estilos.formulario} onSubmit={guardar} noValidate>
        {mostrarAlerta && <Alerta>{mensajeParaMostrar(error)}</Alerta>}
        {!editando && base && (
          <Alerta tipo="aviso">La máquina ya quedó registrada. Guarda de nuevo para terminar de subir la foto.</Alerta>
        )}

        <Seccion numero={1} titulo="Información">
          <CampoTexto
            etiqueta="Nombre de la máquina"
            valor={campos.nombre}
            onCambiar={(nombre) => cambiar({ nombre: nombre.slice(0, 80) })}
            pista="Ej.: Caminadora Pro X"
            autoComplete="off"
            autoFocus={!editando}
            error={errorDe("nombre")}
          />
          <div className={estilos.fila2}>
            <CampoTexto
              etiqueta="Código de la máquina"
              valor={campos.codigo_equipo}
              onCambiar={(codigo) => cambiar({ codigo_equipo: codigo.toUpperCase().replace(/\s/g, "").slice(0, 20) })}
              pista="Ej.: CAR-001"
              autoComplete="off"
              error={errorDe("codigo_equipo")}
            />
            <CampoTexto
              etiqueta="Número de serie"
              valor={campos.numero_serie}
              onCambiar={(serie) => cambiar({ numero_serie: serie.toUpperCase().replace(/\s/g, "").slice(0, 40) })}
              pista="Como figura en la placa"
              autoComplete="off"
              error={errorDe("numero_serie")}
            />
          </div>
          <CampoTexto
            etiqueta="Marca (opcional)"
            valor={campos.marca}
            onCambiar={(marca) => cambiar({ marca: marca.slice(0, 60) })}
            pista="Ej.: Life Fitness"
            autoComplete="off"
            error={errorDe("marca")}
          />
          <SelectorFoto
            actual={quitarFoto ? null : (base?.foto_url ?? null)}
            vistaNueva={fotoNueva?.vista ?? null}
            onElegir={(archivo, vista) => {
              setFotoNueva({ archivo, vista });
              setQuitarFoto(false);
              setErrorFoto(undefined);
            }}
            onQuitar={() => {
              setFotoNueva(null);
              setQuitarFoto(true);
              setErrorFoto(undefined);
            }}
            error={errorFoto}
            onError={setErrorFoto}
          />
        </Seccion>

        <Seccion numero={2} titulo="Clasificación">
          <CampoSeleccion
            etiqueta="Categoría"
            valor={campos.categoria}
            onCambiar={(categoria) => cambiar({ categoria })}
            opciones={categorias}
            vacio="Elige la categoría"
            ayuda={categorias.find((opcion) => opcion.valor === campos.categoria)?.descripcion || undefined}
            error={errorDe("categoria")}
          />
          {puedeAgregarOpciones && (
            <AgregarOpcion
              tipo="categoria"
              texto="Agregar categoría"
              onAgregada={(nueva) => {
                setCategoriasNuevas((lista) => [...lista, comoOpcion(nueva)]);
                cambiar({ categoria: nueva.identificador });
                onActualizado();
              }}
            />
          )}
          <CampoSeleccion
            etiqueta="Grupo muscular principal"
            valor={campos.grupo_principal}
            onCambiar={(grupo_principal) =>
              cambiar({
                grupo_principal,
                grupos_secundarios: campos.grupos_secundarios.filter((grupo) => grupo !== grupo_principal),
              })
            }
            opciones={grupos}
            vacio="Elige el grupo que más trabaja"
            ayuda={grupos.find((opcion) => opcion.valor === campos.grupo_principal)?.descripcion || undefined}
            error={errorDe("grupo_principal")}
          />
          {puedeAgregarOpciones && (
            <AgregarOpcion
              tipo="grupo_muscular"
              texto="Agregar grupo muscular"
              onAgregada={(nuevo) => {
                setGruposNuevos((lista) => [...lista, comoOpcion(nuevo)]);
                if (!campos.grupo_principal) cambiar({ grupo_principal: nuevo.identificador });
                onActualizado();
              }}
            />
          )}
          <SelectorGrupos
            opciones={secundariosPosibles}
            elegidos={campos.grupos_secundarios}
            maximo={opciones.maximo_secundarios}
            onCambiar={(grupos_secundarios) => cambiar({ grupos_secundarios })}
            error={errorDe("grupos_secundarios")}
          />
          <CampoSeleccion
            etiqueta="Nivel de impacto"
            valor={campos.impacto}
            onCambiar={(nivel) => cambiar({ impacto: nivel as ImpactoMaquina })}
            opciones={opciones.impactos}
            vacio="Elige el nivel de impacto"
            ayuda={impacto?.descripcion ?? "Las rutinas evitan las de alto impacto si el socio reporta molestias."}
            error={errorDe("impacto")}
          />
          {!puedeAgregarOpciones && (
            <p className={estilos.nota}>¿Falta una categoría o un grupo? Pídelo a la administración general.</p>
          )}
        </Seccion>

        <Seccion numero={3} titulo={editando ? "Sede" : "Sede y estado"}>
          {sedes ? (
            <CampoSeleccion
              etiqueta="Sede"
              valor={campos.sede}
              onCambiar={(sede) => cambiar({ sede })}
              opciones={sedes.map((sede) => ({ valor: sede.identificador, texto: sede.nombre }))}
              vacio="Elige la sede"
              ayuda={sedes.length === 0 ? "Aún no hay sedes activas." : undefined}
              error={errorDe("sede")}
            />
          ) : (
            <p className={estilos.sedeFija}>
              Sede: <strong>{base?.sede?.nombre ?? sedePropia ?? "tu sede"}</strong>
            </p>
          )}
          {!editando && (
            <CampoSeleccion
              etiqueta="Estado inicial"
              valor={campos.estado}
              onCambiar={(estado) => cambiar({ estado: estado as EstadoMaquina })}
              opciones={opciones.estados}
              error={errorDe("estado")}
            />
          )}
          {editando && <p className={estilos.nota}>El estado se cambia desde el menú ⋯ de la tarjeta.</p>}
        </Seccion>
      </form>
    </PanelLateral>
  );
}
