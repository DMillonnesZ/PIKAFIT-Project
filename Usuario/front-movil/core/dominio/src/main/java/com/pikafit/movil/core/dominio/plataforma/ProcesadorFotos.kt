package com.pikafit.movil.core.dominio.plataforma

import com.pikafit.movil.core.dominio.modelo.ArchivoLocal

/**
 * Prepara la foto de perfil que eligió: la recorta al centro en un cuadrado y la reduce a JPEG liviano, así nunca se
 * sube la foto original del celular (varios MB). null si no es una imagen que se pueda leer.
 */
interface ProcesadorFotos {
    suspend fun reducir(referencia: String): ArchivoLocal?
}
