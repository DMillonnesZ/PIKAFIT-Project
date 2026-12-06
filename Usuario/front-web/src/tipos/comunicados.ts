/** Contrato de los comunicados del gimnasio (back de Usuario: ComunicadoResponse y ComunicadosResponse). */

export type TipoComunicado = "aviso" | "promocion" | "evento" | "mantenimiento";

export interface Comunicado {
  identificador: string;
  titulo: string;
  mensaje: string;
  tipo: TipoComunicado;
  tipo_texto: string;
  foto_url?: string;
  publicado_en?: string;
  /** "25/11/2026". */
  fecha_texto: string;
}

export interface PaginaComunicados {
  pagina: number;
  total: number;
  hay_mas: boolean;
  comunicados: Comunicado[];
}
