package com.pikafit.movil.feature.clinicas.di

import com.pikafit.movil.core.dominio.repositorio.SesionRepositorio

/** Lo que necesitan las clínicas, como contrato: la app lo cumple con los repositorios compartidos. */
interface DependenciasClinicas {
    val sesion: SesionRepositorio
}
