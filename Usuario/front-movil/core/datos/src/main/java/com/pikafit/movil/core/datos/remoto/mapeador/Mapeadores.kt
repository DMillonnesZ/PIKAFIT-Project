package com.pikafit.movil.core.datos.remoto.mapeador

import com.pikafit.movil.core.datos.remoto.dto.AtencionDto
import com.pikafit.movil.core.datos.remoto.dto.AvisoDto
import com.pikafit.movil.core.datos.remoto.dto.ClinicasCercanasDto
import com.pikafit.movil.core.datos.remoto.dto.ComoLlegarDto
import com.pikafit.movil.core.datos.remoto.dto.DetalleClinicaDto
import com.pikafit.movil.core.datos.remoto.dto.MisResultadosDto
import com.pikafit.movil.core.datos.remoto.dto.PuntoRutaDto
import com.pikafit.movil.core.datos.remoto.dto.SocioDto
import com.pikafit.movil.core.dominio.modelo.ArchivoResultado
import com.pikafit.movil.core.dominio.modelo.Atencion
import com.pikafit.movil.core.dominio.modelo.Aviso
import com.pikafit.movil.core.dominio.modelo.ClinicaResumen
import com.pikafit.movil.core.dominio.modelo.ClinicasCercanas
import com.pikafit.movil.core.dominio.modelo.ComoLlegar
import com.pikafit.movil.core.dominio.modelo.DetalleClinica
import com.pikafit.movil.core.dominio.modelo.DiaHorario
import com.pikafit.movil.core.dominio.modelo.Indicacion
import com.pikafit.movil.core.dominio.modelo.MisResultados
import com.pikafit.movil.core.dominio.modelo.OpcionRuta
import com.pikafit.movil.core.dominio.modelo.OrigenClinicas
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.modelo.PuntoRuta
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

fun ClinicasCercanasDto.aDominio() = ClinicasCercanas(
    origen = when (origen) {
        "ubicacion" -> OrigenClinicas.Ubicacion
        "sede" -> OrigenClinicas.Sede
        else -> OrigenClinicas.SinUbicacion
    },
    mensaje = mensaje,
    clinicas = clinicas.map { clinica ->
        ClinicaResumen(
            identificador = clinica.identificador,
            nombre = clinica.nombre,
            direccion = clinica.direccion,
            distrito = clinica.distrito,
            distanciaTexto = clinica.distanciaTexto,
            horarioResumen = clinica.horarioResumen,
            abiertaAhora = clinica.abiertaAhora,
            fotoUrl = clinica.fotoUrl,
        )
    },
)

fun DetalleClinicaDto.aDominio() = DetalleClinica(
    identificador = identificador,
    nombre = nombre,
    descripcion = descripcion,
    direccion = direccion,
    distrito = distrito,
    provincia = provincia,
    telefono = telefono,
    fotoUrl = fotoUrl,
    horario = horario.map { DiaHorario(it.nombre, it.abierto, it.apertura, it.cierre) },
    abiertaAhora = abiertaAhora,
    guia = guia,
    mapaUrl = mapaUrl,
    distanciaTexto = distanciaTexto,
)

fun ComoLlegarDto.aDominio() = ComoLlegar(
    desdeSede = origen == "sede",
    desde = desde.aDominio(),
    hasta = hasta.aDominio(),
    mensaje = mensaje,
    opciones = opciones.map { opcion ->
        OpcionRuta(
            modo = opcion.modo,
            nombre = opcion.nombre,
            disponible = opcion.disponible,
            duracionTexto = opcion.duracionTexto,
            distanciaTexto = opcion.distanciaTexto,
            indicaciones = opcion.indicaciones.map { Indicacion(it.texto, it.distanciaTexto, it.icono) },
            mapaUrl = opcion.mapaUrl,
            mensaje = opcion.mensaje,
            trazo = opcion.trazo.mapNotNull { par -> if (par.size >= 2) Punto(par[0], par[1]) else null },
        )
    },
)

private fun PuntoRutaDto.aDominio() = PuntoRuta(nombre = nombre, punto = Punto(latitud, longitud))

fun AtencionDto.aDominio() = Atencion(
    codigo = codigo,
    clinicaIdentificador = clinica.identificador,
    clinicaNombre = clinica.nombre,
    pendiente = estado == "pendiente",
    mensaje = mensaje,
    enLaClinica = enLaClinica == true,
)

fun MisResultadosDto.aDominio() = MisResultados(
    estado = estado,
    mensaje = mensaje,
    maximoArchivos = maximoArchivos,
    tamanoMaximoMb = tamanoMaximoMb,
    archivos = archivos.map { ArchivoResultado(it.codigo, it.nombre, it.tamanoTexto, it.subidoEn) },
)
