package com.pikafit.movil.core.red

/** Marca un método de la API que no lleva token ni intenta renovar la sesión ante un 401 (activar, entrar…). */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Publica
