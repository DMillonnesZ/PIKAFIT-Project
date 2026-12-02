import { useEffect, useState, type FormEvent } from "react";
import { CampoSeleccion } from "@/componentes/sedes/CamposSede";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { rutinasServicio } from "@/servicios/rutinasServicio";
import type { Opcion } from "@/tipos/maquinas";
import type { Clasificacion, ObjetivoRutina, PerfilClasificacion, Rutina } from "@/tipos/rutinas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import estilos from "./DialogoClasificacion.module.css";
import { MedioEjercicio } from "./MedioEjercicio";

interface Props {
  /** El perfil que muestra el panel (el de ejemplo al entrar). */
  perfil: PerfilClasificacion;
  objetivos: readonly Opcion[];
  onProbado: (perfil: PerfilClasificacion) => void;
  onAbrirRutina: (rutina: Rutina) => void;
  onCerrar: () => void;
}

const CANTIDAD = 10;

interface Campos {
  objetivo: string;
  imc: string;
  masa_muscular: string;
  movilidad_limitada: boolean;
  molestias: boolean;
}

const numero = (texto: string) => Number(texto.replace(",", "."));

/**
 * Probar la clasificación con otro perfil de ejemplo: el back lee el perfil, calcula el nivel sugerido y ordena las
 * rutinas por coincidencia. Lo mismo hará el Coach IA con los resultados de cada socio en la app.
 */
export function DialogoClasificacion({
  perfil,
  objetivos,
  onProbado,
  onAbrirRutina,
  onCerrar,
}: Props) {
  const [campos, setCampos] = useState<Campos>({
    objetivo: perfil.objetivo,
    imc: String(perfil.imc),
    masa_muscular: String(perfil.masa_muscular),
    movilidad_limitada: perfil.movilidad_limitada,
    molestias: perfil.molestias,
  });
  const [resultado, setResultado] = useState<Clasificacion | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<ErrorApi | null>(null);

  async function clasificar(datos: PerfilClasificacion) {
    setCargando(true);
    setError(null);
    try {
      setResultado(await rutinasServicio.clasificar(datos, CANTIDAD));
      return true;
    } catch (e) {
      setError(ErrorApi.desde(e));
      return false;
    } finally {
      setCargando(false);
    }
  }

  // Al abrir, la lista completa del perfil que muestra el panel; después clasifica el botón
  useEffect(() => {
    const control = new AbortController();
    rutinasServicio
      .clasificar(perfil, CANTIDAD, { signal: control.signal })
      .then(setResultado)
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setError(ErrorApi.desde(e));
      })
      .finally(() => setCargando(false));
    return () => control.abort();
  }, [perfil]);

  async function probar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    if (cargando) return;
    const datos: PerfilClasificacion = {
      objetivo: campos.objetivo as ObjetivoRutina,
      imc: numero(campos.imc),
      masa_muscular: numero(campos.masa_muscular),
      movilidad_limitada: campos.movilidad_limitada,
      molestias: campos.molestias,
    };
    if (await clasificar(datos)) onProbado(datos);
  }

  const cambiar = (nuevos: Partial<Campos>) =>
    setCampos((actuales) => ({ ...actuales, ...nuevos }));
  const errorDe = (campo: string) => error?.errorDe(campo);

  return (
    <PanelLateral
      titulo="Clasificación con IA"
      descripcion="Prueba un perfil de ejemplo y mira qué rutinas del catálogo le recomendaría."
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar}>
            Cerrar
          </Boton>
          <Boton
            tipo="submit"
            tamano="compacto"
            cargando={cargando}
            formulario="formulario-clasificacion"
          >
            Clasificar
          </Boton>
        </>
      }
    >
      <form
        id="formulario-clasificacion"
        className={estilos.formulario}
        onSubmit={probar}
        noValidate
      >
        {error && !Object.keys(error.errores).length && (
          <Alerta>{mensajeParaMostrar(error)}</Alerta>
        )}
        <CampoSeleccion
          etiqueta="Objetivo"
          valor={campos.objetivo}
          onCambiar={(objetivo) => cambiar({ objetivo })}
          opciones={objetivos}
          error={errorDe("objetivo")}
        />
        <div className={estilos.fila2}>
          <CampoTexto
            etiqueta="IMC"
            valor={campos.imc}
            onCambiar={(imc) => cambiar({ imc: imc.replace(/[^\d.,]/g, "").slice(0, 5) })}
            pista="Ej.: 27.4"
            autoComplete="off"
            error={errorDe("imc")}
          />
          <CampoTexto
            etiqueta="Masa muscular (%)"
            valor={campos.masa_muscular}
            onCambiar={(masa) =>
              cambiar({ masa_muscular: masa.replace(/[^\d.,]/g, "").slice(0, 5) })
            }
            pista="Ej.: 31.8"
            autoComplete="off"
            error={errorDe("masa_muscular")}
          />
        </div>
        <label className={estilos.casilla}>
          <input
            type="checkbox"
            checked={campos.movilidad_limitada}
            onChange={(evento) => cambiar({ movilidad_limitada: evento.target.checked })}
          />
          <span>Movilidad limitada</span>
        </label>
        <label className={estilos.casilla}>
          <input
            type="checkbox"
            checked={campos.molestias}
            onChange={(evento) => cambiar({ molestias: evento.target.checked })}
          />
          <span>Molestias articulares o de columna</span>
        </label>
      </form>

      {resultado && (
        <section className={estilos.resultado} aria-live="polite">
          <h3 className={estilos.titulo}>
            Nivel sugerido: <strong>{resultado.perfil.nivel_sugerido}</strong>
          </h3>
          <ul className={estilos.indicadores}>
            {resultado.perfil.indicadores.map((indicador) => (
              <li key={indicador.clave}>
                <span>{indicador.titulo}</span>
                <strong>{indicador.valor}</strong>
                <small>{indicador.detalle}</small>
              </li>
            ))}
          </ul>
          {resultado.recomendadas.length === 0 ? (
            <p className={estilos.vacio}>Aún no hay rutinas con ejercicios en el catálogo.</p>
          ) : (
            <ol className={estilos.lista}>
              {resultado.recomendadas.map(({ rutina, coincidencia }, i) => (
                <li key={rutina.identificador}>
                  <button
                    type="button"
                    className={estilos.rutina}
                    onClick={() => onAbrirRutina(rutina)}
                  >
                    <span className={estilos.puesto}>{i + 1}</span>
                    <span className={estilos.miniatura}>
                      <MedioEjercicio
                        medio={rutina.portada}
                        nombre={rutina.nombre}
                        tamanoIcono={20}
                      />
                    </span>
                    <span className={estilos.texto}>
                      <span className={estilos.nombre}>{rutina.nombre}</span>
                      <span className={estilos.detalle}>
                        {rutina.objetivo_texto} · {rutina.nivel_texto} ·{" "}
                        {rutina.sede?.nombre ?? "Sin sede"}
                      </span>
                    </span>
                    <span className={estilos.coincidencia}>{coincidencia}%</span>
                  </button>
                </li>
              ))}
            </ol>
          )}
        </section>
      )}
    </PanelLateral>
  );
}
