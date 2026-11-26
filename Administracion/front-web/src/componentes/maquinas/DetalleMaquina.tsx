import { useEffect, useState } from "react";
import { Boton } from "@/componentes/ui/Boton";
import { IconoPesa, IconoQr } from "@/componentes/ui/Iconos";
import { PanelLateral } from "@/componentes/ui/PanelLateral";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { maquinasServicio } from "@/servicios/maquinasServicio";
import type { Maquina } from "@/tipos/maquinas";
import { formatearFecha } from "@/utils/tiempo";
import { InsigniaMaquina } from "./InsigniaMaquina";
import estilos from "./DetalleMaquina.module.css";

interface Props {
  maquina: Maquina;
  /** Sube tras cada cambio: recarga la máquina. */
  version: number;
  onEditar: (maquina: Maquina) => void;
  onDescargarQr: (maquina: Maquina) => void;
  onCerrar: () => void;
}

const TEXTO_DISPONIBLE = {
  operativa: "Disponible para los socios y sus rutinas.",
  mantenimiento: "No se ofrece a los socios mientras esté en mantenimiento.",
  fuera_servicio: "No se ofrece a los socios: está fuera de servicio.",
} as const;

/** Detalle de la máquina: foto, datos y su QR (para imprimirlo). Sus cambios quedan en la bitácora (Reportes). */
export function DetalleMaquina({ maquina: inicial, version, onEditar, onDescargarQr, onCerrar }: Props) {
  const [maquina, setMaquina] = useState(inicial);
  const [qr, setQr] = useState<string | null>(null);
  const [falloQr, setFalloQr] = useState(false);
  const identificador = inicial.identificador;

  // La máquina al día (otra cuenta pudo cambiarla)
  useEffect(() => {
    const control = new AbortController();
    maquinasServicio
      .obtener(identificador, { signal: control.signal })
      .then(setMaquina)
      .catch(() => undefined); // se queda con la de la grilla
    return () => control.abort();
  }, [identificador, version]);

  useEffect(() => {
    const control = new AbortController();
    let url: string | null = null;
    maquinasServicio
      .qr(identificador, { signal: control.signal })
      .then((imagen) => {
        url = URL.createObjectURL(imagen);
        setQr(url);
      })
      .catch((e: unknown) => {
        if (!esCancelacion(e)) setFalloQr(true);
      });
    return () => {
      control.abort();
      if (url) URL.revokeObjectURL(url);
    };
  }, [identificador]);

  const datos: [string, string][] = [
    ["Código", maquina.codigo_equipo],
    ["Número de serie", maquina.numero_serie],
    ["Marca", maquina.marca || "—"],
    ["Categoría", maquina.categoria?.nombre ?? "—"],
    ["Grupos musculares", maquina.grupos_musculares.map((grupo) => grupo.nombre).join(", ") || "—"],
    ["Impacto", maquina.impacto_texto],
    ["Sede", maquina.sede?.nombre ?? "—"],
    ["Registrada", formatearFecha(maquina.fecha_creacion)],
  ];

  return (
    <PanelLateral
      titulo="Detalle de la máquina"
      onCerrar={onCerrar}
      pie={
        <>
          <Boton variante="discreto" onClick={onCerrar}>
            Cerrar
          </Boton>
          <Boton tamano="compacto" onClick={() => onEditar(maquina)}>
            Editar máquina
          </Boton>
        </>
      }
    >
      <div className={estilos.detalle}>
        <div className={`${estilos.marco} ${maquina.disponible ? "" : estilos.apagada}`}>
          {maquina.foto_url ? (
            <img className={estilos.foto} src={maquina.foto_url} alt="" />
          ) : (
            <span className={`${estilos.foto} ${estilos.sinFoto}`} aria-hidden="true">
              <IconoPesa tamano={44} />
            </span>
          )}
        </div>

        <header className={estilos.cabecera}>
          <h3 className={estilos.nombre}>{maquina.nombre}</h3>
          <div className={estilos.estado}>
            <InsigniaMaquina estado={maquina.estado} texto={maquina.estado_texto} />
            <span>desde el {formatearFecha(maquina.fecha_estado)}</span>
          </div>
          <p className={estilos.disponible}>{TEXTO_DISPONIBLE[maquina.estado]}</p>
        </header>

        <dl className={estilos.datos}>
          {datos.map(([etiqueta, valor]) => (
            <div key={etiqueta}>
              <dt>{etiqueta}</dt>
              <dd>{valor}</dd>
            </div>
          ))}
        </dl>

        <section className={estilos.bloque} aria-labelledby="titulo-qr">
          <h4 id="titulo-qr" className={estilos.subtitulo}>
            Código QR
          </h4>
          <div className={estilos.qr}>
            <div className={estilos.imagenQr}>
              {qr ? (
                <img src={qr} alt={`Código QR de ${maquina.nombre}`} />
              ) : (
                <span className={estilos.qrVacio}>{falloQr ? "No se pudo cargar." : "Cargando…"}</span>
              )}
            </div>
            <div className={estilos.textoQr}>
              <p>Imprímelo y pégalo en la máquina: el socio lo escanea desde la app para identificarla.</p>
              <button type="button" className={estilos.descargar} onClick={() => onDescargarQr(maquina)}>
                <IconoQr tamano={16} />
                Descargar QR
              </button>
            </div>
          </div>
        </section>
      </div>
    </PanelLateral>
  );
}
