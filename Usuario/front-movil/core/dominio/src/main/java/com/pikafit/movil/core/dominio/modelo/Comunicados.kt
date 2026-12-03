package com.pikafit.movil.core.dominio.modelo

/** Los tipos de comunicado que publica el panel, con el nombre de su filtro. */
enum class TipoComunicado(val clave: String, val plural: String) {
    Aviso("aviso", "Avisos"),
    Promocion("promocion", "Promociones"),
    Evento("evento", "Eventos"),
    Mantenimiento("mantenimiento", "Mantenimiento"),
    ;

    companion object {
        fun de(clave: String?): TipoComunicado = entries.firstOrNull { it.clave == clave } ?: Aviso
    }
}

/** Un comunicado del gimnasio para su sede o para todas. */
data class Comunicado(
    val identificador: String,
    val titulo: String,
    val mensaje: String,
    val tipo: TipoComunicado,
    val tipoTexto: String,
    val fotoUrl: String?,
    /** Milisegundos epoch en que se publicó (null si no vino). */
    val publicadoEnMs: Long?,
    /** "25/11/2026", listo para mostrar. */
    val fechaTexto: String,
)

/** Una página de comunicados, del más reciente al más antiguo. */
data class PaginaComunicados(val pagina: Int, val hayMas: Boolean, val comunicados: List<Comunicado>)
