/** Contrato de la API de sedes (back: sedes/api/serializers.py). */

export interface AdministradorDeSede {
  identificador: string;
  nombre: string;
}

export interface Sede {
  identificador: string;
  nombre: string;
  descripcion: string;
  direccion: string;
  departamento: string;
  provincia: string;
  distrito: string;
  /** null: aún no se marcó en el mapa. */
  latitud: number | null;
  longitud: number | null;
  telefono: string;
  telefono_secundario: string;
  correo: string;
  /** "HH:MM" en 24 horas. */
  hora_apertura: string;
  hora_cierre: string;
  activa: boolean;
  /** Siempre hay una sola: sus administradores tienen acceso total al panel. */
  principal: boolean;
  foto_url: string | null;
  administradores: AdministradorDeSede[];
  fecha_creacion: string;
}

/** Datos que se registran o editan (el estado, la principal y la foto van por rutas propias). */
export type DatosSede = Pick<
  Sede,
  | "nombre"
  | "descripcion"
  | "direccion"
  | "departamento"
  | "provincia"
  | "distrito"
  | "latitud"
  | "longitud"
  | "telefono"
  | "telefono_secundario"
  | "correo"
  | "hora_apertura"
  | "hora_cierre"
>;

/** Solo los datos que cambian. */
export type PeticionEditarSede = Partial<DatosSede>;

/** Catálogo de ubigeo del Perú (back: sedes/dominio/datos/ubigeo.json), ordenado alfabéticamente. */
export interface Provincia {
  nombre: string;
  distritos: string[];
}

export interface Departamento {
  nombre: string;
  provincias: Provincia[];
}
