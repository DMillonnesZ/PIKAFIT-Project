"""
Catálogo de parámetros del sistema (HU-060): qué se puede configurar, en qué unidad, con qué rango y con qué
valor por defecto.

La base de datos solo guarda los valores que el administrador cambió. El texto, el rango y el valor por defecto
viven aquí, en el código, para que no se puedan alterar desde la API. Los demás módulos leen un parámetro con
services.obtener_valor(CLAVE_...).
"""
from dataclasses import dataclass

# Grupos en el orden en que se muestran en la pantalla de configuración: clave -> nombre visible
GRUPOS: dict[str, str] = {
    "acceso": "Acceso al panel",
    "membresias": "Membresías",
    "evaluacion_medica": "Evaluación médica",
    "clinicas": "Clínicas cercanas",
    "entrenamiento": "Entrenamiento",
}


@dataclass(frozen=True)
class DefinicionParametro:
    clave: str
    nombre: str
    descripcion: str
    unidad: str
    minimo: int
    maximo: int
    por_defecto: int
    grupo: str

    def __post_init__(self):
        if not self.minimo <= self.por_defecto <= self.maximo:
            raise ValueError(f"El valor por defecto de {self.clave} está fuera de su rango.")
        if self.grupo not in GRUPOS:
            raise ValueError(f"El grupo de {self.clave} no existe.")


# Claves: las usan los servicios de otros módulos para leer el valor vigente
CLAVE_INTENTOS_INICIO_SESION = "intentos_inicio_sesion"
CLAVE_BLOQUEO_INICIO_SESION_MINUTOS = "bloqueo_inicio_sesion_minutos"
CLAVE_DIAS_AVISO_VENCIMIENTO = "dias_aviso_vencimiento_membresia"
CLAVE_PASE_MEDICO_MINUTOS = "pase_medico_vigencia_minutos"
CLAVE_RESULTADOS_MEDICOS_DIAS = "resultados_medicos_vigencia_dias"
CLAVE_SOCIO_INACTIVO_DIAS = "socio_inactivo_dias"
CLAVE_RADIO_CLINICAS_KM = "clinicas_radio_busqueda_km"
CLAVE_MAXIMO_CLINICAS = "clinicas_maximo_resultados"
CLAVE_ARCHIVO_TAMANO_MAXIMO_MB = "archivo_tamano_maximo_mb"
CLAVE_UMBRAL_FATIGA = "umbral_fatiga"
CLAVE_UMBRAL_SUENO_HORAS = "umbral_sueno_horas"
CLAVE_RPE_SOBRECARGA = "rpe_sobrecarga"
CLAVE_RPE_DESCARGA = "rpe_descarga"
CLAVE_RPE_SESIONES_MINIMAS = "rpe_sesiones_minimas"

CATALOGO: tuple[DefinicionParametro, ...] = (
    DefinicionParametro(
        CLAVE_INTENTOS_INICIO_SESION, "Intentos de inicio de sesión",
        "Intentos fallidos seguidos permitidos antes de bloquear temporalmente el acceso al correo.",
        "intentos", 3, 10, 5, "acceso",
    ),
    DefinicionParametro(
        CLAVE_BLOQUEO_INICIO_SESION_MINUTOS, "Duración del bloqueo de acceso",
        "Minutos que permanece bloqueado el acceso tras superar los intentos permitidos.",
        "minutos", 5, 120, 15, "acceso",
    ),
    DefinicionParametro(
        CLAVE_DIAS_AVISO_VENCIMIENTO, "Aviso de vencimiento de la membresía",
        "Días de anticipación con los que se avisa al socio, por notificación push, que su plan está por vencer.",
        "días", 1, 30, 7, "membresias",
    ),
    DefinicionParametro(
        CLAVE_SOCIO_INACTIVO_DIAS, "Inactividad del socio",
        "Días sin registrar actividad tras los cuales se considera inactivo a un socio.",
        "días", 7, 60, 14, "membresias",
    ),
    DefinicionParametro(
        CLAVE_PASE_MEDICO_MINUTOS, "Vigencia del pase médico",
        "Minutos que el pase médico con código QR puede usarse desde que el socio lo genera.",
        "minutos", 5, 60, 15, "evaluacion_medica",
    ),
    DefinicionParametro(
        CLAVE_RESULTADOS_MEDICOS_DIAS, "Vigencia de los resultados médicos",
        "Días que los resultados médicos del socio se consideran vigentes para recomendar rutinas y nutrición.",
        "días", 30, 365, 90, "evaluacion_medica",
    ),
    DefinicionParametro(
        CLAVE_ARCHIVO_TAMANO_MAXIMO_MB, "Tamaño máximo de archivos",
        "Tamaño máximo de cada archivo que se sube al sistema, como los resultados médicos del socio.",
        "MB", 1, 50, 10, "evaluacion_medica",
    ),
    DefinicionParametro(
        CLAVE_RADIO_CLINICAS_KM, "Radio de búsqueda de clínicas",
        "Distancia máxima desde la ubicación del socio para mostrarle clínicas cercanas.",
        "km", 1, 50, 10, "clinicas",
    ),
    DefinicionParametro(
        CLAVE_MAXIMO_CLINICAS, "Clínicas a mostrar",
        "Cantidad máxima de clínicas que se muestran al socio en la lista de cercanas.",
        "clínicas", 1, 20, 5, "clinicas",
    ),
    DefinicionParametro(
        CLAVE_UMBRAL_FATIGA, "Umbral de fatiga",
        "Nivel de fatiga reportado por el socio (escala de 1 a 10) desde el cual se reduce la carga de la rutina.",
        "puntos", 1, 10, 7, "entrenamiento",
    ),
    DefinicionParametro(
        CLAVE_UMBRAL_SUENO_HORAS, "Umbral de sueño",
        "Horas de sueño por debajo de las cuales se reduce la carga de la rutina.",
        "horas", 3, 12, 6, "entrenamiento",
    ),
    DefinicionParametro(
        CLAVE_RPE_SOBRECARGA, "RPE para sobrecarga",
        "RPE semanal promedio (escala de 1 a 10) hasta el cual se aumenta la carga. Debe ser menor que el RPE para descarga.",
        "RPE", 1, 10, 6, "entrenamiento",
    ),
    DefinicionParametro(
        CLAVE_RPE_DESCARGA, "RPE para descarga",
        "RPE semanal promedio (escala de 1 a 10) desde el cual se reduce la carga. Entre ambos RPE se mantiene la carga.",
        "RPE", 1, 10, 9, "entrenamiento",
    ),
    DefinicionParametro(
        CLAVE_RPE_SESIONES_MINIMAS, "Sesiones mínimas con RPE",
        "Sesiones con RPE registrado que se necesitan en la semana para calcular su tendencia.",
        "sesiones", 1, 14, 3, "entrenamiento",
    ),
)

# Pares que deben mantener su orden: el primero siempre menor que el segundo (zona de mantenimiento entre ambos)
MENOR_QUE: tuple[tuple[str, str], ...] = ((CLAVE_RPE_SOBRECARGA, CLAVE_RPE_DESCARGA),)

CATALOGO_POR_CLAVE: dict[str, DefinicionParametro] = {definicion.clave: definicion for definicion in CATALOGO}
