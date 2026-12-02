"""
Clasificación de rutinas para un perfil (panel "Clasificación con IA").

Por ahora son reglas fijas que leen el perfil igual que lo hará el Coach IA: objetivo, IMC, masa muscular,
movilidad y molestias. El panel solo prueba perfiles de ejemplo: los resultados médicos reales de cada socio los
ve únicamente su asistente en la app. Puntaje sobre 100: objetivo 45, nivel 25, impacto 20 y movilidad 10.
"""
from dataclasses import dataclass

from rutinas.dominio.constantes import Nivel, Objetivo

ORDEN_NIVEL = [Nivel.PRINCIPIANTE, Nivel.INTERMEDIO, Nivel.AVANZADO]
ORDEN_IMPACTO = {"bajo": 0, "moderado": 1, "alto": 2}
OBJETIVOS_CERCANOS = {
    frozenset({Objetivo.MOVILIDAD, Objetivo.REHABILITACION}),
    frozenset({Objetivo.HIPERTROFIA, Objetivo.FUERZA}),
}


@dataclass(frozen=True)
class Perfil:
    objetivo: str
    imc: float
    masa_muscular: float  # % del peso
    movilidad_limitada: bool
    molestias: bool  # articulares o de columna


PERFIL_EJEMPLO = Perfil(objetivo=Objetivo.PERDIDA_GRASA, imc=27.4, masa_muscular=31.8, movilidad_limitada=True,
                        molestias=False)


def texto_imc(imc: float) -> str:
    if imc < 18.5:
        return "Bajo peso"
    if imc < 25:
        return "Peso saludable"
    if imc < 30:
        return "Sobrepeso"
    return "Obesidad"


def texto_masa(masa: float) -> str:
    if masa < 25:
        return "Por desarrollar"
    if masa < 33:
        return "Buena base"
    return "Alta"


def nivel_sugerido(perfil: Perfil) -> str:
    if perfil.imc >= 30 or perfil.masa_muscular < 25 or perfil.movilidad_limitada:
        return Nivel.PRINCIPIANTE
    if perfil.masa_muscular >= 33 and perfil.imc < 27:
        return Nivel.AVANZADO
    return Nivel.INTERMEDIO


def cuida_impacto(perfil: Perfil) -> bool:
    """Con molestias u obesidad se prefieren máquinas guiadas sin carga en la columna."""
    return perfil.molestias or perfil.imc >= 30


def indicadores(perfil: Perfil) -> list[dict]:
    """Lo que muestra la tarjeta del perfil: valor, lectura y barra (0 a 100)."""
    return [
        {"clave": "imc", "titulo": "IMC", "valor": f"{perfil.imc:.1f}",
         "detalle": f"{texto_imc(perfil.imc)} · objetivo: {Objetivo(perfil.objetivo).label.lower()}",
         "barra": round(min(perfil.imc / 40, 1) * 100), "tono": "atencion" if perfil.imc >= 25 else "bien"},
        {"clave": "masa_muscular", "titulo": "Masa muscular", "valor": f"{perfil.masa_muscular:.1f}%",
         "detalle": texto_masa(perfil.masa_muscular), "barra": round(min(perfil.masa_muscular / 45, 1) * 100),
         "tono": "bien" if perfil.masa_muscular >= 25 else "atencion"},
        {"clave": "movilidad", "titulo": "Movilidad", "valor": "Limitada" if perfil.movilidad_limitada else "Buena",
         "detalle": "Priorizar movilidad" if perfil.movilidad_limitada else "Sin restricciones",
         "barra": 30 if perfil.movilidad_limitada else 90, "tono": "atencion" if perfil.movilidad_limitada else "bien"},
    ]


def puntaje(perfil: Perfil, objetivo: str, nivel: str, impacto_maximo: str | None) -> int:
    """Coincidencia de 0 a 100 entre el perfil y una rutina (impacto_maximo: el de su máquina más exigente)."""
    if objetivo == perfil.objetivo:
        puntos = 45
    elif frozenset({objetivo, perfil.objetivo}) in OBJETIVOS_CERCANOS:
        puntos = 25
    else:
        puntos = 0
    distancia = abs(ORDEN_NIVEL.index(Nivel(nivel)) - ORDEN_NIVEL.index(Nivel(nivel_sugerido(perfil))))
    puntos += (25, 12, 0)[distancia]
    exigencia = ORDEN_IMPACTO.get(impacto_maximo or "bajo", 0)
    puntos += (20, 10, 0)[exigencia] if cuida_impacto(perfil) else 20
    if not perfil.movilidad_limitada or objetivo in (Objetivo.MOVILIDAD, Objetivo.REHABILITACION):
        puntos += 10
    return puntos
