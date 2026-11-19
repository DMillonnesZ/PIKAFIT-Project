/** Contrato de la API de parámetros del sistema (back: parametros/api/serializers.py). */

export interface Parametro {
  clave: string;
  nombre: string;
  descripcion: string;
  unidad: string;
  minimo: number;
  maximo: number;
  por_defecto: number;
  /** Clave del grupo (acceso, membresias…) y su nombre visible: arman las secciones de la pantalla. */
  grupo: string;
  grupo_nombre: string;
  valor: number;
  /** null si nunca se cambió (rige el valor por defecto). */
  fecha_actualizacion: string | null;
  actualizado_por: string | null;
}

/** PATCH /parametros: los valores de una sección, todo o nada. */
export interface PeticionGuardarParametros {
  valores: Record<string, number>;
}
