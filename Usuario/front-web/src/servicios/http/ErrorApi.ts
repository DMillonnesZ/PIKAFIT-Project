import axios from "axios";
import { mensajeDe } from "@/constantes/mensajes";
import type { CodigoError, CodigoErrorApi, CuerpoError, ErroresPorCampo } from "@/tipos/api";

interface DatosErrorApi {
  status: number;
  codigo: CodigoError;
  mensaje: string;
  errores?: ErroresPorCampo;
  ruta?: string;
  fecha?: string | null;
  reintentarEn?: number | null;
  idSolicitud?: string | null;
}

/**
 * Único tipo de error que sale de servicios/.
 * Las páginas solo atrapan ErrorApi, venga de un 400, un 500, la falta de internet o un tiempo agotado.
 */
export class ErrorApi extends Error {
  /** 0 cuando el back no llegó a responder (sin conexión o tiempo agotado). */
  readonly status: number;
  readonly codigo: CodigoError;
  readonly errores: ErroresPorCampo;
  readonly ruta: string;
  readonly fecha: string | null;
  /** Segundos que pide esperar el back (cabecera Retry-After de un 429). */
  readonly reintentarEn: number | null;
  /** Id de la solicitud (cabecera X-Request-ID): permite encontrar el error en los logs del back. */
  readonly idSolicitud: string | null;

  constructor(datos: DatosErrorApi) {
    super(datos.mensaje);
    this.name = "ErrorApi";
    this.status = datos.status;
    this.codigo = datos.codigo;
    this.errores = datos.errores ?? {};
    this.ruta = datos.ruta ?? "";
    this.fecha = datos.fecha ?? null;
    this.reintentarEn = datos.reintentarEn ?? null;
    this.idSolicitud = datos.idSolicitud ?? null;
  }

  get sinRespuesta(): boolean {
    return this.status === 0;
  }

  get deServidor(): boolean {
    return this.status >= 500;
  }

  /** Primer mensaje de un campo, para mostrarlo debajo del input. */
  errorDe(campo: string): string | undefined {
    return this.errores[campo]?.[0];
  }

  /** Convierte cualquier error (de axios o no) en un ErrorApi. */
  static desde(error: unknown): ErrorApi {
    if (error instanceof ErrorApi) return error;

    if (!axios.isAxiosError(error)) {
      return new ErrorApi({
        status: 0,
        codigo: "ERROR_DESCONOCIDO",
        mensaje: mensajeDe("ERROR_DESCONOCIDO"),
      });
    }

    const respuesta = error.response;
    if (!respuesta) {
      const codigo =
        error.code === "ECONNABORTED" || error.code === "ETIMEDOUT" ? "TIEMPO_AGOTADO" : "SIN_CONEXION";
      return new ErrorApi({ status: 0, codigo, mensaje: mensajeDe(codigo) });
    }

    const reintentarEn = segundosDe(respuesta.headers["retry-after"]);
    const idSolicitud = textoDe(respuesta.headers["x-request-id"]);
    const cuerpo: unknown = respuesta.data;

    if (esCuerpoError(cuerpo)) {
      return new ErrorApi({
        status: cuerpo.status,
        codigo: cuerpo.codigo,
        // En 5xx se muestra el texto del front: nunca un detalle técnico del servidor
        mensaje: cuerpo.status >= 500 ? mensajeDe(cuerpo.codigo) : cuerpo.message,
        errores: cuerpo.errors,
        ruta: cuerpo.path,
        fecha: cuerpo.timestamp,
        reintentarEn,
        idSolicitud,
      });
    }

    // Respuesta sin el formato del back (por ejemplo, un 502 de nginx)
    const codigo = codigoPorEstado(respuesta.status);
    return new ErrorApi({
      status: respuesta.status,
      codigo,
      mensaje: mensajeDe(codigo),
      reintentarEn,
      idSolicitud,
    });
  }
}

function esCuerpoError(valor: unknown): valor is CuerpoError {
  return (
    typeof valor === "object" &&
    valor !== null &&
    "status" in valor &&
    "codigo" in valor &&
    "message" in valor
  );
}

function codigoPorEstado(status: number): CodigoErrorApi | "ERROR_DESCONOCIDO" {
  if (status === 401) return "NO_AUTENTICADO";
  if (status === 403) return "SIN_PERMISO";
  if (status === 404) return "NO_ENCONTRADO";
  if (status === 413) return "ARCHIVO_MUY_GRANDE"; // el proxy corta la subida antes de llegar al back
  if (status === 429) return "DEMASIADAS_SOLICITUDES";
  if (status === 503) return "SERVICIO_NO_DISPONIBLE";
  if (status >= 500) return "ERROR_INTERNO";
  return "ERROR_DESCONOCIDO";
}

function textoDe(cabecera: unknown): string | null {
  return typeof cabecera === "string" && cabecera ? cabecera : null;
}

function segundosDe(cabecera: unknown): number | null {
  const segundos = Number(cabecera);
  return Number.isFinite(segundos) && segundos > 0 ? segundos : null;
}