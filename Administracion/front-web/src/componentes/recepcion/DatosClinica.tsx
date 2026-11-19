import { useState, type FormEvent } from "react";
import { IconoConfiguracion } from "@/componentes/ui/Iconos";
import { recepcionServicio } from "@/servicios/recepcionServicio";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Clinica } from "@/tipos/clinicas";
import { mensajeParaMostrar } from "@/utils/mensajeDeError";
import { formatearTelefono } from "@/utils/sedes";
import estilos from "./DatosClinica.module.css";

interface Props {
  clinica: Clinica | null;
  /** Solo el administrador de la clínica cambia teléfono y correo; la recepción los consulta. */
  editable: boolean;
  onGuardada: (clinica: Clinica) => void;
}

/** Datos de la clínica que el socio ve en la app: dirección, teléfono, correo y horario. */
export function DatosClinica({ clinica, editable, onGuardada }: Props) {
  const [editando, setEditando] = useState(false);
  const [telefono, setTelefono] = useState("");
  const [correo, setCorreo] = useState("");
  const [guardando, setGuardando] = useState(false);
  const [error, setError] = useState<ErrorApi | null>(null);

  function empezar() {
    if (!clinica) return;
    setTelefono(clinica.telefono);
    setCorreo(clinica.correo);
    setError(null);
    setEditando(true);
  }

  async function guardar(evento: FormEvent) {
    evento.preventDefault();
    setGuardando(true);
    try {
      onGuardada(await recepcionServicio.editarMiClinica({ telefono: telefono.trim(), correo: correo.trim() }));
      setEditando(false);
    } catch (fallo) {
      setError(ErrorApi.desde(fallo));
    } finally {
      setGuardando(false);
    }
  }

  return (
    <form className={estilos.tarjeta} onSubmit={(evento) => void guardar(evento)}>
      <h2 className={estilos.titulo}>
        <IconoConfiguracion tamano={22} />
        Datos de la clínica
      </h2>
      {!clinica ? (
        <p className={estilos.ayuda}>Cargando…</p>
      ) : (
        <dl className={estilos.lista}>
          <Dato etiqueta="Nombre de la clínica" valor={clinica.nombre} />
          <Dato etiqueta="Dirección" valor={[clinica.direccion, clinica.distrito].filter(Boolean).join(", ")} />
          <div>
            <dt>Teléfono</dt>
            {editando ? (
              <dd>
                <input
                  className={estilos.campo}
                  value={telefono}
                  onChange={(evento) => setTelefono(evento.target.value)}
                  inputMode="tel"
                  aria-invalid={Boolean(error?.errorDe("telefono"))}
                />
                {error?.errorDe("telefono") && <small className={estilos.error}>{error.errorDe("telefono")}</small>}
              </dd>
            ) : (
              <dd className={estilos.valor}>{clinica.telefono ? formatearTelefono(clinica.telefono) : "—"}</dd>
            )}
          </div>
          <div>
            <dt>Correo</dt>
            {editando ? (
              <dd>
                <input
                  className={estilos.campo}
                  type="email"
                  value={correo}
                  onChange={(evento) => setCorreo(evento.target.value)}
                  aria-invalid={Boolean(error?.errorDe("correo"))}
                />
                {error?.errorDe("correo") && <small className={estilos.error}>{error.errorDe("correo")}</small>}
              </dd>
            ) : (
              <dd className={estilos.valor}>{clinica.correo || "—"}</dd>
            )}
          </div>
          <Dato etiqueta="Horario de atención" valor={clinica.horario_resumen || "—"} />
        </dl>
      )}
      {error && !error.errorDe("telefono") && !error.errorDe("correo") && (
        <p className={estilos.error}>{mensajeParaMostrar(error)}</p>
      )}
      {editable && clinica && (
        <div className={estilos.botones}>
          {editando ? (
            <>
              <button type="submit" className={estilos.guardar} disabled={guardando}>
                {guardando ? "Guardando…" : "Guardar cambios"}
              </button>
              <button type="button" className={estilos.cancelar} onClick={() => setEditando(false)} disabled={guardando}>
                Cancelar
              </button>
            </>
          ) : (
            <button type="button" className={estilos.guardar} onClick={empezar}>
              Editar teléfono y correo
            </button>
          )}
        </div>
      )}
    </form>
  );
}

function Dato({ etiqueta, valor }: { etiqueta: string; valor: string }) {
  return (
    <div>
      <dt>{etiqueta}</dt>
      <dd className={estilos.valor}>{valor || "—"}</dd>
    </div>
  );
}
