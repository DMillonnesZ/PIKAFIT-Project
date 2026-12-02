import { IconoChevronDerecha, IconoEscanear, IconoUsuarios } from "@/componentes/ui/Iconos";
import { Paginacion } from "@/componentes/ui/Paginacion";
import type { Atencion, PaginaAtenciones } from "@/tipos/recepcion";
import { iniciales } from "@/utils/nombres";
import { horaDe } from "@/utils/tiempo";
import estilos from "./ListaPendientes.module.css";

interface Props {
  /** La página que mandó el back: plegada trae las primeras; desplegada, una página completa. */
  pendientes: PaginaAtenciones | null;
  desplegada: boolean;
  /** Cuántas se ven plegada: con más, aparece la flecha para ver las demás. */
  plegadas: number;
  onDesplegar: (desplegada: boolean) => void;
  onCambiarPagina: (pagina: number) => void;
  /** La que está en la tarjeta del QR. */
  elegida: string | null;
  filtrada: boolean;
  /** La clínica está fuera de su horario: no se generan QR. */
  cerrada: boolean;
  onElegir: (atencion: Atencion) => void;
}

/**
 * Socios que pidieron su atención en PikaFit (web o app) para esta clínica, por orden de llegada; cada uno con "Generar
 * QR". Se ven las primeras y la flecha despliega las demás, por páginas.
 */
export function ListaPendientes({
  pendientes,
  desplegada,
  plegadas,
  onDesplegar,
  onCambiarPagina,
  elegida,
  filtrada,
  cerrada,
  onElegir,
}: Props) {
  const filas = pendientes?.resultados ?? [];
  const total = pendientes?.total ?? 0;
  return (
    <section className={estilos.tarjeta}>
      <header className={estilos.cabecera}>
        <h2 className={estilos.titulo}>
          <IconoUsuarios tamano={22} />
          Solicitudes pendientes
        </h2>
        {pendientes && <span className={estilos.contador}>{total}</span>}
      </header>
      {pendientes === null ? (
        <p className={estilos.vacio}>Cargando las solicitudes…</p>
      ) : filas.length === 0 ? (
        <p className={estilos.vacio}>
          {filtrada
            ? "Ninguna solicitud con ese DNI."
            : "Aún no hay solicitudes. Aparecen aquí cuando el socio pide su atención en PikaFit."}
        </p>
      ) : (
        <ul className={estilos.lista}>
          {filas.map((atencion) => {
            const activa = atencion.codigo === elegida;
            return (
              <li key={atencion.codigo} className={`${estilos.fila} ${activa ? estilos.activa : ""}`}>
                <span className={estilos.avatar} aria-hidden="true">
                  {atencion.socio ? iniciales(atencion.socio.nombre_completo) : "?"}
                </span>
                <span className={estilos.datos}>
                  <span className={estilos.nombre}>{atencion.socio?.nombre_completo ?? "Socio eliminado"}</span>
                  <span className={estilos.detalle}>
                    {atencion.socio ? `DNI ${atencion.socio.dni} · ` : ""}
                    {horaDe(atencion.creada_en)}
                  </span>
                  {/* Ya se le generó un QR y venció: hay que generarle otro */}
                  {atencion.qr_generado && !atencion.qr_vigente_hasta && !activa && (
                    <span className={estilos.aviso}>QR vencido</span>
                  )}
                </span>
                <button
                  type="button"
                  className={`${estilos.generar} ${cerrada ? estilos.bloqueado : ""}`}
                  onClick={() => onElegir(atencion)}
                  disabled={activa || cerrada}
                  title={cerrada ? "Se genera cuando la clínica atiende" : undefined}
                  aria-label={`Generar QR para ${atencion.socio?.nombre_completo ?? "el socio"}`}
                >
                  <IconoEscanear tamano={16} />
                  {/* Siempre "Generar QR": el nuevo reemplaza al anterior y el nombre del socio no se recorta */}
                  {activa ? "En atención" : "Generar QR"}
                </button>
              </li>
            );
          })}
        </ul>
      )}
      {total > plegadas && (
        <footer className={estilos.pie}>
          {desplegada && pendientes && (
            <Paginacion pagina={pendientes.pagina} paginas={pendientes.paginas} onCambiar={onCambiarPagina} />
          )}
          <button
            type="button"
            className={`${estilos.desplegar} ${desplegada ? estilos.desplegado : ""}`}
            aria-expanded={desplegada}
            onClick={() => onDesplegar(!desplegada)}
          >
            {desplegada ? "Ver menos" : `Ver ${total - plegadas} más`}
            <IconoChevronDerecha tamano={18} />
          </button>
        </footer>
      )}
    </section>
  );
}
