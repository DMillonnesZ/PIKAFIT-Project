package com.pikafit.movil.core.datos.remoto.mapeador

import com.pikafit.movil.core.datos.remoto.dto.AvisoDto
import com.pikafit.movil.core.datos.remoto.dto.SocioDto
import com.pikafit.movil.core.dominio.modelo.Aviso
import com.pikafit.movil.core.dominio.modelo.Socio

// DTO del back → modelo del dominio. Si el JSON cambia, solo cambian los DTO y estas funciones

fun SocioDto.aDominio() = Socio(
    identificador = identificador,
    nombres = nombres,
    apellidos = apellidos,
    correo = correo,
    pendientes = pendientes,
)

fun AvisoDto.aDominio() = Aviso(
    identificador = identificador,
    titulo = titulo,
    mensaje = mensaje,
    tipo = tipo,
    tipoTexto = tipoTexto,
)
