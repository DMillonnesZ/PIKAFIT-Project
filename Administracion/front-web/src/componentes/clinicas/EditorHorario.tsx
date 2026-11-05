import { DIAS_SEMANA } from "@/constantes/clinicas";
import type { HorarioDia } from "@/tipos/clinicas";
import estilos from "./EditorHorario.module.css";

interface Props {
  valor: HorarioDia[];
  onCambiar: (horario: HorarioDia[]) => void;
  error?: string;
  deshabilitado?: boolean;
}

/** Horario de atención por día: cada día se abre o cierra y tiene su hora de apertura y cierre. */
export function EditorHorario({ valor, onCambiar, error, deshabilitado = false }: Props) {
  function cambiarDia(indice: number, cambios: Partial<HorarioDia>) {
    onCambiar(valor.map((dia, i) => (i === indice ? { ...dia, ...cambios } : dia)));
  }

  function abrir(indice: number, abierto: boolean) {
    const dia = valor[indice];
    // Al abrir un día sin horas se proponen las del primer día abierto
    const modelo = valor.find((otro) => otro.abierto && otro.apertura) ?? { apertura: "08:00", cierre: "18:00" };
    cambiarDia(indice, abierto
      ? { abierto, apertura: dia.apertura || modelo.apertura, cierre: dia.cierre || modelo.cierre }
      : { abierto, apertura: "", cierre: "" });
  }

  function copiarLunes() {
    const lunes = valor[0];
    onCambiar(valor.map((dia) => ({ ...dia, abierto: lunes.abierto, apertura: lunes.apertura, cierre: lunes.cierre })));
  }

  return (
    <div className={estilos.editor}>
      <div className={`${estilos.tabla} ${error ? estilos.conError : ""}`} role="group" aria-label="Horario de atención">
        {DIAS_SEMANA.map(({ dia, nombre }, indice) => {
          const actual = valor[indice];
          return (
            <div key={dia} className={`${estilos.fila} ${actual.abierto ? "" : estilos.cerrado}`}>
              <label className={estilos.dia}>
                <input
                  type="checkbox"
                  checked={actual.abierto}
                  disabled={deshabilitado}
                  onChange={(evento) => abrir(indice, evento.target.checked)}
                />
                {nombre}
              </label>
              {actual.abierto ? (
                <div className={estilos.horas}>
                  <input
                    type="time"
                    aria-label={`${nombre}: abre a las`}
                    value={actual.apertura}
                    disabled={deshabilitado}
                    onChange={(evento) => cambiarDia(indice, { apertura: evento.target.value })}
                  />
                  <span aria-hidden="true">–</span>
                  <input
                    type="time"
                    aria-label={`${nombre}: cierra a las`}
                    value={actual.cierre}
                    disabled={deshabilitado}
                    onChange={(evento) => cambiarDia(indice, { cierre: evento.target.value })}
                  />
                </div>
              ) : (
                <span className={estilos.textoCerrado}>Cerrado</span>
              )}
            </div>
          );
        })}
      </div>
      <button type="button" className={estilos.copiar} onClick={copiarLunes} disabled={deshabilitado}>
        Copiar el horario del lunes a toda la semana
      </button>
      {error && <p className={`${estilos.error} anim-entrar-arriba`}>{error}</p>}
    </div>
  );
}
