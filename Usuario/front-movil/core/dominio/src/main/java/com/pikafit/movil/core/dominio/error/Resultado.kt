package com.pikafit.movil.core.dominio.error

/** Lo que devuelve cada repositorio: el valor o el error ya traducido. Nunca lanza excepciones a la UI. */
sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>
    data class Fallo(val error: ErrorDominio) : Resultado<Nothing>
}

inline fun <T, R> Resultado<T>.map(transformar: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(transformar(valor))
    is Resultado.Fallo -> this
}
