package com.pikafit.movil.feature.acceso.di

import com.pikafit.movil.core.dominio.repositorio.CuentaRepositorio
import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio

/**
 * Lo que necesita el acceso, como contrato: la app lo cumple con los repositorios compartidos que ya creó. El módulo
 * no sabe de dónde salen (API, caché o pruebas).
 */
interface DependenciasAcceso {
    val sesion: SesionRepositorio
    val cuenta: CuentaRepositorio
}
