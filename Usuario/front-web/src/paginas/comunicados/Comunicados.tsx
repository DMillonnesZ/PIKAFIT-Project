import { useEffect, useRef, useState, type ComponentType, type CSSProperties } from "react";
import { useSearchParams } from "react-router-dom";
import { Alerta } from "@/componentes/ui/Alerta";
import { Boton } from "@/componentes/ui/Boton";
import {
  IconoCalendario,
  IconoCampana,
  IconoEtiqueta,
  IconoHerramienta,
  type PropsIcono,
} from "@/componentes/ui/Iconos";
import { useNoLeidos } from "@/hooks/useNoLeidos";
import { comunicadosServicio } from "@/servicios/comunicadosServicio";
import { esCancelacion } from "@/servicios/http/clienteHttp";
import { ErrorApi } from "@/servicios/http/ErrorApi";
import type { Comunicado, TipoComunicado } from "@/tipos/comunicados";
import estilos from "./Comunicados.module.css";

const ICONOS: Record<TipoComunicado, ComponentType<PropsIcono>> = {
  aviso: IconoCampana,
  promocion: IconoEtiqueta,
  evento: IconoCalendario,
  mantenimiento: IconoHerramienta,
};

/** Más que esto (o con saltos de línea) se muestra recortado con "Leer más". */
const LARGO_CORTO = 220;
/** Publicado hace menos que esto: lleva la marca "Nuevo". */
const NUEVO_MS = 24 * 60 * 60 * 1000;

const TIPOS: { valor: TipoComunicado; texto: string }[] = [
  { valor: "aviso", texto: "Avisos" },
  { valor: "promocion", texto: "Promociones" },
  { valor: "evento", texto: "Eventos" },
  { valor: "mantenimiento", texto: "Mantenimiento" },
];

const DIA = new Intl.DateTimeFormat("es-PE", { weekday: "long", day: "numeric", month: "long" });
const HORA = new Intl.DateTimeFormat("es-PE", { hour: "numeric", minute: "2-digit" });

/** "Hoy", "Ayer" o "lunes, 30 de noviembre": para agrupar la lista por día. */
function nombreDelDia(fecha: Date, hoy: Date): string {
  const dias = Math.round(
    (new Date(hoy.toDateString()).getTime() - new Date(fecha.toDateString()).getTime()) / 86_400_000,
  );
  if (dias === 0) return "Hoy";
  if (dias === 1) return "Ayer";
  const texto = DIA.format(fecha);
  return texto.charAt(0).toUpperCase() + texto.slice(1);
}

/** Los comunicados agrupados por el día en que se publicaron, en el mismo orden (del más nuevo al más antiguo). */
function porDia(comunicados: Comunicado[], ahora: number): { dia: string; comunicados: Comunicado[] }[] {
  const hoy = new Date(ahora);
  const grupos: { dia: string; comunicados: Comunicado[] }[] = [];
  for (const comunicado of comunicados) {
    const dia = comunicado.publicado_en
      ? nombreDelDia(new Date(comunicado.publicado_en), hoy)
      : comunicado.fecha_texto;
    const ultimo = grupos.at(-1);
    if (ultimo?.dia === dia) ultimo.comunicados.push(comunicado);
    else grupos.push({ dia, comunicados: [comunicado] });
  }
  return grupos;
}

/**
 * En la computadora van de a dos por fila: el último publicado con foto (principal) ocupa la fila entera, igual que
 * el que quedaría solo al final.
 */
function conAncho(comunicados: Comunicado[], primerDia: boolean) {
  const principal = primerDia && Boolean(comunicados[0]?.foto_url);
  const resto = comunicados.length - (principal ? 1 : 0);
  return comunicados.map((comunicado, indice) => ({
    comunicado,
    principal: principal && indice === 0,
    completa: indice === comunicados.length - 1 && resto % 2 === 1,
  }));
}

function TarjetaComunicado({
  comunicado,
  destacado,
  principal,
  completa,
  orden,
  ahora,
}: {
  comunicado: Comunicado;
  destacado: boolean;
  principal: boolean;
  /** Quedaría sola en su fila: ocupa todo el ancho. */
  completa: boolean;
  orden: number;
  /** Cuándo se abrió la pantalla: para la marca "Nuevo". */
  ahora: number;
}) {
  const [abierto, setAbierto] = useState(destacado);
  const largo = comunicado.mensaje.length > LARGO_CORTO || comunicado.mensaje.split("\n").length > 3;
  const Icono = ICONOS[comunicado.tipo] ?? IconoCampana;
  const publicado = comunicado.publicado_en ? new Date(comunicado.publicado_en) : null;
  const nuevo = publicado !== null && ahora - publicado.getTime() < NUEVO_MS;
  const clases = [
    estilos.comunicado,
    estilos[comunicado.tipo] ?? "",
    destacado ? estilos.destacado : "",
    principal ? estilos.principal : "",
    completa ? estilos.completa : "",
    "anim-entrar-arriba",
  ];
  return (
    <li
      id={`comunicado-${comunicado.identificador}`}
      className={clases.join(" ")}
      style={{ "--retraso": `${Math.min(orden, 8) * 70}ms` } as CSSProperties}
    >
      {comunicado.foto_url && (
        <div className={estilos.foto}>
          <img src={comunicado.foto_url} alt="" loading="lazy" />
        </div>
      )}
      <div className={estilos.cuerpo}>
        <div className={estilos.cabecera}>
          <span className={estilos.icono} aria-hidden="true">
            <Icono tamano={18} />
          </span>
          <span className={estilos.tipo}>{comunicado.tipo_texto}</span>
          {nuevo && <span className={estilos.nuevo}>Nuevo</span>}
          {publicado && <time dateTime={comunicado.publicado_en}>{HORA.format(publicado)}</time>}
        </div>
        <h3>{comunicado.titulo}</h3>
        <p className={`${estilos.mensaje} ${largo && !abierto ? estilos.recortado : ""}`}>{comunicado.mensaje}</p>
        {largo && (
          <button type="button" className={estilos.leer} onClick={() => setAbierto(!abierto)} aria-expanded={abierto}>
            {abierto ? "Ver menos" : "Leer más"}
          </button>
        )}
      </div>
    </li>
  );
}

/**
 * Comunicados: los avisos, promociones, eventos y mantenimientos que el gimnasio publica en el panel para su sede o
 * para todas, del más reciente al más antiguo. Si llega desde una notificación (?ver=…), ese queda abierto y a la vista.
 */
export function Comunicados() {
  const [parametros] = useSearchParams();
  const ver = parametros.get("ver");
  const [comunicados, setComunicados] = useState<Comunicado[] | null>(null);
  const [pagina, setPagina] = useState(1);
  const [hayMas, setHayMas] = useState(false);
  const [cargandoMas, setCargandoMas] = useState(false);
  const [error, setError] = useState("");
  const [filtro, setFiltro] = useState<TipoComunicado | null>(null);
  const [ahora] = useState(Date.now);
  const { cantidad, marcarVistos } = useNoLeidos();
  const [recarga, setRecarga] = useState(0);
  const desplazado = useRef(false);

  useEffect(() => {
    const controlador = new AbortController();
    const opciones = { signal: controlador.signal };
    Promise.all([
      comunicadosServicio.listar(1, opciones),
      ver ? comunicadosServicio.detalle(ver, opciones).catch(() => null) : Promise.resolve(null),
    ])
      .then(([primera, elegido]) => {
        // El de la notificación va primero si no está entre los más recientes
        const lista = primera.comunicados;
        const extra = elegido && !lista.some((uno) => uno.identificador === elegido.identificador) ? [elegido] : [];
        setComunicados([...extra, ...lista]);
        setHayMas(primera.hay_mas);
      })
      .catch((causa: unknown) => {
        if (!esCancelacion(causa)) setError(ErrorApi.desde(causa).message);
      });
    return () => controlador.abort();
  }, [ver, recarga]);

  // Al abrirla, todos quedan vistos (el número de la campana vuelve a 0). Si llega uno nuevo mientras está abierta,
  // la lista se vuelve a cargar y también queda visto
  const primeraVista = useRef(true);
  useEffect(() => {
    const primera = primeraVista.current;
    primeraVista.current = false;
    if (!primera && cantidad === 0) return;
    void marcarVistos().then(() => {
      if (!primera) setRecarga((vez) => vez + 1);
    });
  }, [cantidad, marcarVistos]);

  useEffect(() => {
    if (!ver || !comunicados || desplazado.current) return;
    desplazado.current = true;
    document.getElementById(`comunicado-${ver}`)?.scrollIntoView({ behavior: "smooth", block: "center" });
  }, [ver, comunicados]);

  async function verMas() {
    setCargandoMas(true);
    setError("");
    try {
      const siguiente = await comunicadosServicio.listar(pagina + 1);
      setComunicados((actuales) => {
        const vistos = new Set(actuales?.map((uno) => uno.identificador));
        return [...(actuales ?? []), ...siguiente.comunicados.filter((uno) => !vistos.has(uno.identificador))];
      });
      setPagina(pagina + 1);
      setHayMas(siguiente.hay_mas);
    } catch (causa) {
      setError(ErrorApi.desde(causa).message);
    } finally {
      setCargandoMas(false);
    }
  }

  const tiposPresentes = TIPOS.map((tipo) => ({
    ...tipo,
    cantidad: comunicados?.filter((uno) => uno.tipo === tipo.valor).length ?? 0,
  })).filter((tipo) => tipo.cantidad > 0);
  const grupos = porDia((comunicados ?? []).filter((uno) => !filtro || uno.tipo === filtro), ahora);

  return (
    <div className={`${estilos.pagina} anim-pagina-entrar`}>
      <header>
        <p className={estilos.antetitulo}>Tu sede</p>
        <h1 className={estilos.titulo}>Comunicados</h1>
      </header>

      {error && <Alerta>{error}</Alerta>}
      {!comunicados && !error && <p className={estilos.cargando}>Cargando comunicados…</p>}

      {comunicados && comunicados.length === 0 && (
        <section className={estilos.vacio}>
          <span className={estilos.iconoVacio} aria-hidden="true">
            <IconoCampana tamano={28} />
          </span>
          <strong>Aún no hay comunicados</strong>
          <p>Cuando tu gimnasio publique uno, lo verás aquí.</p>
        </section>
      )}

      {comunicados && comunicados.length > 0 && (
        <>
          {/* Filtro por tipo: solo los tipos que hay, con cuántos */}
          <div className={estilos.filtros} role="group" aria-label="Filtrar por tipo">
            <button
              type="button"
              className={filtro === null ? estilos.filtroElegido : undefined}
              aria-pressed={filtro === null}
              onClick={() => setFiltro(null)}
            >
              Todos <span>{comunicados.length}</span>
            </button>
            {tiposPresentes.map((tipo) => (
              <button
                key={tipo.valor}
                type="button"
                className={`${estilos[tipo.valor] ?? ""} ${filtro === tipo.valor ? estilos.filtroElegido : ""}`}
                aria-pressed={filtro === tipo.valor}
                onClick={() => setFiltro(filtro === tipo.valor ? null : tipo.valor)}
              >
                {tipo.texto} <span>{tipo.cantidad}</span>
              </button>
            ))}
          </div>

          {/* Por día; al cambiar el filtro la lista vuelve a entrar */}
          <div key={filtro ?? "todos"} className={estilos.dias}>
            {grupos.map((grupo, indiceGrupo) => (
              <section key={grupo.dia} className={estilos.dia} aria-label={grupo.dia}>
                <h2 className={`${estilos.nombreDia} anim-entrar-arriba`}>
                  <span>{grupo.dia}</span>
                </h2>
                <ul className={estilos.lista}>
                  {conAncho(grupo.comunicados, indiceGrupo === 0).map(({ comunicado, principal, completa }, indice) => (
                    <TarjetaComunicado
                      key={comunicado.identificador}
                      comunicado={comunicado}
                      destacado={comunicado.identificador === ver}
                      principal={principal}
                      completa={completa}
                      orden={indice}
                      ahora={ahora}
                    />
                  ))}
                </ul>
              </section>
            ))}
          </div>
        </>
      )}

      {hayMas && (
        <Boton tamano="compacto" variante="discreto" cargando={cargandoMas} onClick={() => void verMas()}>
          Ver más comunicados
        </Boton>
      )}
    </div>
  );
}
