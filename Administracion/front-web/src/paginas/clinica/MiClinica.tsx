import { useEffect, useState, type FormEvent } from "react";
import { EditorHorario } from "@/componentes/clinicas/EditorHorario";
import { EditorRequisitos } from "@/componentes/clinicas/EditorRequisitos";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import { CampoTelefono } from "@/componentes/ui/CampoTelefono";
import { CampoTexto } from "@/componentes/ui/CampoTexto";
import { IconoClinicas, IconoCorreo } from "@/componentes/ui/Iconos";
import { Notificacion } from "@/componentes/ui/Notificacion";
import { PantallaCarga } from "@/componentes/ui/PantallaCarga";
import { Seccion } from "@/componentes/ui/SeccionFormulario";
import { ErrorDeCarga } from "@/paginas/errores/ErrorPantallaCompleta";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import { recepcionServicio, type CambiosMiClinica } from "@/servicios/recepcionServicio";
import type { Clinica, HorarioDia } from "@/tipos/clinicas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearTelefono } from "@/utils/sedes";
import { validarCorreo, validarHorario, validarTelefono } from "@/utils/validaciones";
import estilos from "./MiClinica.module.css";

interface Formulario {
  telefono: string;
  correo: string;
  horario: HorarioDia[];
  requisitos: string[];
}

type Campo = keyof Formulario;

function desde(clinica: Clinica): Formulario {
  return { telefono: clinica.telefono, correo: clinica.correo, horario: clinica.horario, requisitos: clinica.requisitos };
}

/** Mismo formato que guarda el registro de clínicas: sin espacios de más y los días cerrados sin horas. */
function limpiar(datos: Formulario): Formulario {
  return {
    telefono: datos.telefono.replace(/[\s\-()]/g, ""),
    correo: datos.correo.trim().toLowerCase(),
    horario: datos.horario.map((dia) => (dia.abierto ? dia : { ...dia, apertura: "", cierre: "" })),
    requisitos: datos.requisitos,
  };
}

/** Solo lo que cambió frente a lo guardado. */
function cambiosDe(limpios: Formulario, guardada: Clinica): CambiosMiClinica {
  const campos: Campo[] = ["telefono", "correo", "horario", "requisitos"];
  return Object.fromEntries(
    campos
      .filter((campo) => JSON.stringify(limpios[campo]) !== JSON.stringify(guardada[campo]))
      .map((campo) => [campo, limpios[campo]]),
  );
}

function validar(datos: Formulario): Partial<Record<Campo, string>> {
  const errores = {
    telefono: validarTelefono(datos.telefono, true),
    correo: datos.correo.trim() ? validarCorreo(datos.correo) : undefined,
    horario: validarHorario(datos.horario),
  };
  return Object.fromEntries(Object.entries(errores).filter(([, mensaje]) => mensaje));
}

/**
 * Configuración de la clínica (solo su administrador): el contacto, el horario y la guía del chequeo que el socio ve
 * en PikaFit (web y app). El nombre, el RUC y la dirección los registra la administración de PikaFit.
 */
export function MiClinica() {
  const [clinica, setClinica] = useState<Clinica | null>(null);
  const [datos, setDatos] = useState<Formulario | null>(null);
  const [errorCarga, setErrorCarga] = useState<ErrorApi | null>(null);
  const [intentoCarga, setIntentoCarga] = useState(0);
  const [intentado, setIntentado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);
  const [guardado, setGuardado] = useState(0);

  useEffect(() => {
    const control = new AbortController();
    recepcionServicio
      .miClinica({ signal: control.signal })
      .then((respuesta) => {
        setClinica(respuesta);
        setDatos(desde(respuesta));
        setErrorCarga(null);
      })
      .catch((fallo: unknown) => {
        if (!esCancelacion(fallo)) setErrorCarga(ErrorApi.desde(fallo));
      });
    return () => control.abort();
  }, [intentoCarga]);

  if (errorCarga) {
    return (
      <ErrorDeCarga
        error={errorCarga}
        onReintentar={() => {
          setErrorCarga(null);
          setIntentoCarga((intento) => intento + 1);
        }}
      />
    );
  }
  if (!clinica || !datos) return <PantallaCarga mensaje="Cargando tu clínica…" />;

  const errores = intentado ? validar(datos) : {};
  const errorDe = (campo: Campo) => errores[campo] ?? error?.errorDe(campo);
  const cambios = cambiosDe(limpiar(datos), clinica);
  const sinCambios = Object.keys(cambios).length === 0;

  function cambiar<C extends Campo>(campo: C) {
    return (valor: Formulario[C]) => {
      setDatos((actual) => (actual ? { ...actual, [campo]: valor } : actual));
      if (error?.errorDe(campo)) setError(null);
    };
  }

  async function guardar(evento: FormEvent) {
    evento.preventDefault();
    if (guardando || !datos) return;
    setIntentado(true);
    if (Object.keys(validar(datos)).length > 0 || sinCambios) return;
    setGuardando(true);
    setError(null);
    try {
      const actualizada = await recepcionServicio.editarMiClinica(cambios);
      setClinica(actualizada);
      setDatos(desde(actualizada));
      setIntentado(false);
      setGuardado((veces) => veces + 1);
    } catch (fallo) {
      setError(ErrorApi.desde(fallo));
    } finally {
      setGuardando(false);
    }
  }

  const errorGeneral = error && !["telefono", "correo", "horario", "requisitos"].some((campo) => error.errorDe(campo));

  return (
    <section className={estilos.pagina}>
      <header className={`${estilos.cabecera} anim-entrar-arriba`}>
        <h1 className={estilos.titulo}>
          <IconoClinicas tamano={30} />
          Configuración de la clínica
        </h1>
        <p className={estilos.subtitulo}>El contacto, el horario y la guía que los socios ven en PikaFit.</p>
      </header>

      <div className={estilos.columnas}>
        <form className={`${estilos.tarjeta} anim-entrar-arriba`} onSubmit={(evento) => void guardar(evento)} noValidate>
          {errorGeneral && <Alerta>{mensajeParaMostrar(error)}</Alerta>}

          <Seccion numero={1} titulo="Contacto">
            <div className={estilos.fila}>
              <CampoTelefono
                etiqueta="Teléfono"
                valor={datos.telefono}
                onCambiar={cambiar("telefono")}
                error={errorDe("telefono")}
              />
              <CampoTexto
                etiqueta="Correo (opcional)"
                tipo="email"
                maxLength={254}
                valor={datos.correo}
                onCambiar={cambiar("correo")}
                icono={<IconoCorreo />}
                autoComplete="off"
                error={errorDe("correo")}
              />
            </div>
          </Seccion>

          <Seccion numero={2} titulo="Horario de atención">
            <EditorHorario
              valor={datos.horario}
              onCambiar={cambiar("horario")}
              error={errorDe("horario")}
              deshabilitado={guardando}
            />
          </Seccion>

          <Seccion numero={3} titulo="Guía del chequeo general">
            <p className={estilos.nota}>Lo que el socio debe llevar o cumplir al venir a la clínica.</p>
            <EditorRequisitos
              valor={datos.requisitos}
              onCambiar={cambiar("requisitos")}
              error={errorDe("requisitos")}
              deshabilitado={guardando}
            />
          </Seccion>

          <div className={estilos.acciones}>
            <Boton
              variante="discreto"
              deshabilitado={guardando || sinCambios}
              onClick={() => {
                setDatos(desde(clinica));
                setIntentado(false);
                setError(null);
              }}
            >
              Descartar cambios
            </Boton>
            <Boton tipo="submit" tamano="compacto" cargando={guardando} deshabilitado={sinCambios}>
              {guardando ? "Guardando…" : "Guardar cambios"}
            </Boton>
          </div>
        </form>

        <aside className={estilos.lateral}>
          <section className={`${estilos.tarjeta} anim-entrar-arriba`}>
            <h2 className={estilos.tituloTarjeta}>Datos de la clínica</h2>
            <dl className={estilos.datos}>
              <Dato etiqueta="Nombre" valor={clinica.nombre} />
              <Dato etiqueta="RUC" valor={clinica.ruc} />
              <Dato
                etiqueta="Dirección"
                valor={[clinica.direccion, clinica.distrito, clinica.provincia].filter(Boolean).join(", ")}
              />
              <Dato etiqueta="Teléfono" valor={clinica.telefono ? formatearTelefono(clinica.telefono) : ""} />
              <Dato etiqueta="Horario" valor={clinica.horario_resumen} />
            </dl>
            <p className={estilos.nota}>Para cambiar el nombre, el RUC o la dirección, comunícate con PikaFit.</p>
          </section>

          <section className={`${estilos.tarjeta} anim-entrar-arriba`}>
            <h2 className={estilos.tituloTarjeta}>Lo que ve el socio</h2>
            <ol className={estilos.guia}>
              {clinica.guia.map((paso) => (
                <li key={paso}>{paso}</li>
              ))}
            </ol>
          </section>
        </aside>
      </div>

      {guardado > 0 && (
        <Notificacion
          key={guardado}
          tipo="exito"
          titulo="Cambios guardados"
          mensaje="Los socios ya ven los datos actualizados en PikaFit."
          onCerrar={() => setGuardado(0)}
        />
      )}
    </section>
  );
}

function Dato({ etiqueta, valor }: { etiqueta: string; valor: string }) {
  return (
    <div>
      <dt>{etiqueta}</dt>
      <dd>{valor || "—"}</dd>
    </div>
  );
}
