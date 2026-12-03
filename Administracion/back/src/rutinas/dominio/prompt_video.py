"""
Instrucción (prompt) del video de un ejercicio para el modelo que lo genera.

El modelo no conoce el gimnasio: todo lo que sabe sale de aquí. Por eso no se le pasa solo el nombre del ejercicio,
sino el contexto que ya está en la base (como en RAG, pero con datos estructurados en lugar de búsqueda por
significado): la máquina, su categoría (cardio, peso libre…), los grupos musculares y el impacto, más quién lo hace
(mujer u hombre) y las indicaciones del personal. Además se fijan restricciones: estilo realista, una sola persona,
técnica correcta, encuadre fijo; y una lista de lo que no debe salir (dibujo, texto, cuerpos deformes…).

El modelo entiende mejor el inglés: la estructura va en inglés y los nombres propios del gimnasio van tal cual,
con su traducción cuando el glosario reconoce el ejercicio o la máquina.
"""
from dataclasses import dataclass, field

from django.utils.text import slugify

PERSONAS = {"mujer": "woman", "hombre": "man"}

# Palabras de ejercicios y máquinas en español -> inglés (las más comunes en un gimnasio)
GLOSARIO = (
    ("peso-muerto", "deadlift"), ("press-de-banca", "bench press"), ("press-militar", "overhead shoulder press"),
    ("hip-thrust", "hip thrust"), ("jalon", "lat pulldown"), ("dominada", "pull-up"), ("fondo", "triceps dip"),
    ("sentadilla", "squat"), ("prensa", "leg press"), ("zancada", "lunge"), ("estocada", "lunge"),
    ("remo", "row"), ("curl", "curl"), ("extension", "extension"), ("elevacion", "raise"),
    ("press", "press"), ("aperturas", "chest fly"), ("plancha", "plank"), ("abdominal", "crunch"),
    ("crunch", "crunch"), ("caminata", "walking"), ("trote", "jogging"), ("carrera", "running"),
    ("bicicleta", "stationary bike"), ("eliptica", "elliptical trainer"), ("caminadora", "treadmill"),
    ("polea", "cable machine"), ("smith", "smith machine"), ("rack", "squat rack with barbell"),
    ("barra", "barbell"), ("mancuerna", "dumbbells"), ("kettlebell", "kettlebell"), ("trx", "suspension straps"),
    ("cajon", "plyometric box"), ("trineo", "sled"), ("estiramiento", "stretching"), ("gluteo", "glutes"),
    ("pierna", "legs"), ("pecho", "chest"), ("espalda", "back"), ("hombro", "shoulders"), ("brazo", "arms"),
    ("core", "core"), ("cuerpo-completo", "full body"), ("biceps", "biceps"), ("triceps", "triceps"),
    ("pantorrilla", "calves"), ("cuadriceps", "quadriceps"), ("isquio", "hamstrings"),
)

# Cómo se mueve según la categoría de la máquina (por palabras de su nombre: el catálogo es editable)
MOVIMIENTO = (
    (("cardio", "caminadora", "eliptica", "bicicleta", "remo-ergometro", "escaladora"),
     "Continuous, steady, rhythmic cardio motion at a moderate pace, no weights, natural breathing."),
    (("peso-libre", "rack", "smith", "barra", "banco"),
     "Free-weight lift with a stable stance, braced core, full range of motion and a controlled lowering phase."),
    (("polea", "multifuncion", "cable"),
     "Cable exercise with constant tension, smooth pull and controlled return to the start."),
    (("funcional", "trx", "kettlebell", "cajon", "trineo"),
     "Dynamic functional movement, athletic and balanced, with safe landings."),
    (("fuerza-guiada", "placas", "maquina"),
     "Guided weight-stack machine movement, seated or supported, slow and controlled."),
)

RITMO = {
    "bajo": "Slow, gentle tempo, joint-friendly.",
    "moderado": "Controlled tempo.",
    "alto": "Powerful but safe execution, never jerky.",
}

NEGATIVO = (
    "cartoon, anime, illustration, 3d render, cgi, painting, drawing, text, letters, watermark, logo, "
    "multiple people, crowd, mirror reflections of people, extra limbs, extra fingers, deformed hands, "
    "distorted face, twisted joints, bad posture, nudity, blurry, low resolution, flickering, camera shake"
)


@dataclass(frozen=True)
class Contexto:
    ejercicio: str
    maquina: str = ""
    categoria: str = ""
    grupos: list[str] = field(default_factory=list)
    impacto: str = ""
    persona: str = "mujer"
    indicaciones: str = ""
    con_foto: bool = False  # el video parte de la foto real de la máquina
    rutina: str = ""  # para la portada: "Nombre (objetivo)" de la rutina


def _traducir(texto: str) -> str:
    """Traducción aproximada por palabras del glosario ("" si no reconoce ninguna)."""
    clave = slugify(texto)
    encontradas = []
    for palabra, ingles in GLOSARIO:
        if palabra in clave and ingles not in encontradas:
            encontradas.append(ingles)
            clave = clave.replace(palabra, " ")
    return " ".join(encontradas)


def _con_traduccion(texto: str) -> str:
    ingles = _traducir(texto)
    return f'"{texto}" ({ingles})' if ingles else f'"{texto}"'


def _movimiento(categoria: str, maquina: str) -> str:
    clave = f"{slugify(categoria)} {slugify(maquina)}"
    for palabras, descripcion in MOVIMIENTO:
        if any(palabra in clave for palabra in palabras):
            return descripcion
    return "Smooth, controlled repetitions with correct technique."


def armar(contexto: Contexto) -> tuple[str, str]:
    """(prompt, prompt negativo). Orden recomendado: quién y qué hace, cómo se mueve, escena, cámara y estilo."""
    persona = PERSONAS.get(contexto.persona, "woman")
    equipo = f" on the {_con_traduccion(contexto.maquina)}" if contexto.maquina else ""
    categoria = f" ({contexto.categoria} equipment)" if contexto.categoria else ""
    grupos = [_traducir(grupo) or grupo for grupo in contexto.grupos]
    partes = [
        f'Cover clip for the gym workout routine "{contexto.rutina}".' if contexto.rutina else "",
        (
            f"A fit, athletic adult {persona} in fitted modern gym clothes performs the exercise "
            f"{_con_traduccion(contexto.ejercicio)}{equipo}{categoria} inside a modern gym."
        ),
        (
            "Keep the exact gym machine from the reference image (same design, colors and position); the person "
            "walks in, sets up on it and starts the exercise."
        ) if contexto.con_foto else "",
        _movimiento(contexto.categoria, contexto.maquina),
        f"The movement targets the {', '.join(grupos)}." if grupos else "",
        RITMO.get(contexto.impacto, ""),
        "Correct, safe technique, as a personal trainer would demonstrate it.",
        "Only one person in the scene. Full body always in frame, side view, static camera at chest height.",
        (
            "Dark modern gym with soft natural light, photorealistic, real skin texture, sharp details, "
            "smooth seamless loop."
        ),
        f"Additional notes (in Spanish): {contexto.indicaciones}" if contexto.indicaciones else "",
    ]
    return " ".join(parte for parte in partes if parte), NEGATIVO
