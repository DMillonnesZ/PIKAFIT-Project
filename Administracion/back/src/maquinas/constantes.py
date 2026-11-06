"""Valores fijos del módulo máquinas (los que tienen lógica atada) y el catálogo inicial."""
from django.db import models


class TipoOpcion(models.TextChoices):
    """
    Catálogos que la administración general mantiene desde el panel (colección opciones_maquina): se agregan,
    renombran o desactivan sin desplegar. La IA recibe el nombre, no el código (HU-021).
    """

    CATEGORIA = "categoria", "categoría"
    GRUPO_MUSCULAR = "grupo_muscular", "grupo muscular"


class Impacto(models.TextChoices):
    """
    Fijo en el código porque tiene lógica atada: la rutina descarta máquinas de alto impacto si el socio reporta
    molestias articulares o de columna (HU-021, HU-023).
    """

    BAJO = "bajo", "Bajo impacto"
    MODERADO = "moderado", "Impacto moderado"
    ALTO = "alto", "Alto impacto"


DESCRIPCION_IMPACTO = {
    Impacto.BAJO: "Guiada, sin carga sobre la columna ni saltos.",
    Impacto.MODERADO: "Algo de carga o impacto controlado.",
    Impacto.ALTO: "Carga sobre la columna (axial) o impacto en las articulaciones.",
}

# Lo que trae una base nueva; luego la administración general lo ajusta desde el panel
CATEGORIAS_INICIALES = (
    ("Cardio", "Caminadoras, elípticas, bicicletas y remos"),
    ("Fuerza guiada", "Máquinas de placas: prensa, extensiones, jalón"),
    ("Poleas / multifunción", "Cruce de poleas y polea dual ajustable"),
    ("Peso libre y racks", "Jaula, Smith y bancos olímpicos"),
    ("Funcional", "Cajones, trineos, TRX y kettlebells"),
)
GRUPOS_INICIALES = (
    ("Pecho", ""),
    ("Espalda", ""),
    ("Hombros", ""),
    ("Brazos", "Bíceps y tríceps"),
    ("Piernas", "Cuádriceps, isquiotibiales y pantorrillas"),
    ("Glúteos", ""),
    ("Core", "Abdomen y zona lumbar"),
    ("Cuerpo completo", "Cardio y funcional"),
)


class Estado(models.TextChoices):
    """
    Solo una máquina operativa está disponible: la ve el socio en su sede (HU-020) y la puede usar la rutina de la IA
    (HU-021 y HU-023). En mantenimiento o fuera de servicio no se asigna en rutinas nuevas (HU-019, RN-10).
    """

    OPERATIVA = "operativa", "Operativa"
    MANTENIMIENTO = "mantenimiento", "En mantenimiento"
    FUERA_SERVICIO = "fuera_servicio", "Fuera de servicio"


CARPETA_FOTOS = "maquinas"
TAMANOS_PAGINA = (6, 12, 24)  # "Mostrar por" de la lista de tarjetas
PREFIJO_QR = "pikafit:maquina:"  # lo que lleva el QR: la app del socio busca la máquina por el token (HU-033)
MAXIMO_OPCIONES = 30  # por catálogo: el formulario sigue siendo un selector usable
MAXIMO_SECUNDARIOS = 4  # grupos musculares que además trabaja la máquina
