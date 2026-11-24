import { useId, useRef } from "react";
import { IconoImagen, IconoSubir } from "@/componentes/ui/Iconos";
import { TIPOS_FOTO } from "@/constantes/sedes";
import estilos from "./SelectorFoto.module.css";

interface Props {
  /** Foto guardada en el back (null si no tiene o si se marcó para quitarla). */
  actual: string | null;
  /** Vista previa (data URL) de la foto nueva elegida en esta edición, aún no subida. */
  vistaNueva: string | null;
  onElegir: (foto: File, vista: string) => void;
  onQuitar: () => void;
  error?: string;
  onError: (mensaje: string) => void;
  /** Título del campo: "Foto del local", "Foto de la máquina", "Imagen"… */
  titulo?: string;
  /** Icono: solo PNG o WebP y la vista previa entera sobre cuadros (para ver la transparencia). */
  modo?: "foto" | "icono";
}

const TIPOS_ICONO = ["image/png", "image/webp"];

/**
 * Foto del local con vista previa. Solo revisa el tipo: el tamaño máximo lo valida el back con el parámetro
 * del sistema (y la reduce y la guarda en WebP).
 */
export function SelectorFoto({
  actual,
  vistaNueva,
  onElegir,
  onQuitar,
  error,
  onError,
  titulo = "Foto del local",
  modo = "foto",
}: Props) {
  const esIcono = modo === "icono";
  const tipos = esIcono ? TIPOS_ICONO : TIPOS_FOTO;
  const entrada = useRef<HTMLInputElement>(null);
  const id = useId();
  const imagen = vistaNueva ?? actual;

  function elegir(archivo: File | undefined) {
    if (!archivo) return;
    if (!tipos.includes(archivo.type)) {
      onError(esIcono ? "El icono debe ser PNG o WebP (mejor con fondo transparente)." : "La foto debe ser una imagen JPG, PNG o WebP.");
      return;
    }
    // Vista previa en memoria (no necesita liberarse como una URL temporal)
    const lector = new FileReader();
    lector.onload = () => {
      if (typeof lector.result === "string") onElegir(archivo, lector.result);
    };
    lector.onerror = () => onError("No se pudo leer la foto. Elige otra.");
    lector.readAsDataURL(archivo);
  }

  return (
    <div className={estilos.grupo}>
      <span className={estilos.etiqueta} id={`${id}-etiqueta`}>
        {titulo} <small>(opcional)</small>
      </span>
      <div
        className={`${estilos.zona} ${error ? estilos.conError : ""}`}
        onDragOver={(evento) => evento.preventDefault()}
        onDrop={(evento) => {
          evento.preventDefault();
          elegir(evento.dataTransfer.files[0]);
        }}
      >
        {imagen ? (
          <img
            className={`${estilos.vista} ${esIcono ? estilos.vistaIcono : ""}`}
            src={imagen}
            alt={`Vista previa: ${titulo.toLowerCase()}`}
          />
        ) : (
          <span className={estilos.marcador} aria-hidden="true">
            <IconoImagen tamano={30} />
          </span>
        )}
        <div className={estilos.textos}>
          <p className={estilos.titulo}>
            {imagen
              ? vistaNueva
                ? "Lista para guardar"
                : "Imagen guardada"
              : esIcono
                ? "Arrastra un icono o elígelo"
                : "Arrastra una foto o elígela"}
          </p>
          <p className={estilos.detalle}>{esIcono ? "PNG o WebP con fondo transparente." : "JPG, PNG o WebP."}</p>
          <div className={estilos.acciones}>
            <button type="button" className={estilos.boton} onClick={() => entrada.current?.click()}>
              <IconoSubir tamano={16} />
              {imagen ? "Cambiar" : esIcono ? "Elegir icono" : "Elegir foto"}
            </button>
            {imagen && (
              <button type="button" className={`${estilos.boton} ${estilos.quitar}`} onClick={onQuitar}>
                Quitar
              </button>
            )}
          </div>
        </div>
        <input
          ref={entrada}
          type="file"
          accept={tipos.join(",")}
          className="solo-lectores"
          aria-labelledby={`${id}-etiqueta`}
          tabIndex={-1}
          onChange={(evento) => {
            elegir(evento.target.files?.[0]);
            evento.target.value = ""; // permite volver a elegir el mismo archivo
          }}
        />
      </div>
      {error && <p className={`${estilos.error} anim-entrar-arriba`}>{error}</p>}
    </div>
  );
}
