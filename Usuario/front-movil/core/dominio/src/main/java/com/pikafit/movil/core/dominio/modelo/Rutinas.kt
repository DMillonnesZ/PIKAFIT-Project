package com.pikafit.movil.core.dominio.modelo

/** Los objetivos de entrenamiento (los mismos del catálogo de rutinas y del perfil), con su texto. */
enum class Objetivo(val clave: String, val texto: String) {
    PerdidaGrasa("perdida_grasa", "Pérdida de grasa"),
    Hipertrofia("hipertrofia", "Hipertrofia"),
    Fuerza("fuerza", "Fuerza"),
    Movilidad("movilidad", "Movilidad"),
    Rehabilitacion("rehabilitacion", "Rehabilitación"),
    ;

    companion object {
        fun de(clave: String?): Objetivo? = entries.firstOrNull { it.clave == clave }
    }
}

/** Foto, GIF o video que sube el panel para una rutina o un ejercicio. */
enum class TipoMedio { Foto, Gif, Video }

data class Medio(val url: String, val tipo: TipoMedio)

/** Una rutina del catálogo del gimnasio (es de todas las sedes); con el análisis de la IA, puede venir recomendada y con su motivo. */
data class RutinaResumen(
    val codigo: String,
    val nombre: String,
    val objetivo: Objetivo?,
    val objetivoTexto: String,
    val nivelTexto: String,
    val duracionMinutos: Int,
    val ejercicios: Int,
    val portada: Medio?,
    val recomendada: Boolean,
    val motivo: String?,
)

/** Las rutinas que el panel publica para todo el gimnasio, sin las que la IA restringe por su salud. */
data class CatalogoRutinas(val analizada: Boolean, val rutinas: List<RutinaResumen>)

data class EjercicioRutina(
    val nombre: String,
    val maquina: String?,
    /** Foto, GIF o video del ejercicio; si no tiene, la foto de la máquina. */
    val medio: Medio?,
    val series: Int,
    val repeticiones: String,
    val descansoSegundos: Int,
)

data class RutinaDetalle(
    val codigo: String,
    val nombre: String,
    val descripcion: String?,
    val objetivoTexto: String,
    val nivelTexto: String,
    val duracionMinutos: Int,
    val portada: Medio?,
    val recomendada: Boolean,
    val motivo: String?,
    val ejercicios: List<EjercicioRutina>,
)

/** "Rutina de hoy": lo que la IA leyó de sus resultados y las rutinas que le recomienda. */
data class Recomendacion(
    /** La IA está configurada en el servidor. */
    val disponible: Boolean,
    val conResultados: Boolean,
    /** Cambió sus resultados después del último análisis. */
    val desactualizada: Boolean,
    /** null: todavía no se analizó. */
    val resumen: String?,
    val cuidados: List<String>,
    val objetivo: Objetivo?,
    val recomendadas: List<RutinaResumen>,
) {
    val analizada: Boolean get() = resumen != null
}
