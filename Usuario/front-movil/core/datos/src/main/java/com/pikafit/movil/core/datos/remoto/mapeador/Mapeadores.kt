package com.pikafit.movil.core.datos.remoto.mapeador

import com.pikafit.movil.core.datos.remoto.dto.AtencionDto
import com.pikafit.movil.core.datos.remoto.dto.AvisoDto
import com.pikafit.movil.core.datos.remoto.dto.CatalogoRutinasDto
import com.pikafit.movil.core.datos.remoto.dto.ClinicasCercanasDto
import com.pikafit.movil.core.datos.remoto.dto.ComoLlegarDto
import com.pikafit.movil.core.datos.remoto.dto.ComunicadoDto
import com.pikafit.movil.core.datos.remoto.dto.ComunicadosDto
import com.pikafit.movil.core.datos.remoto.dto.DetalleClinicaDto
import com.pikafit.movil.core.datos.remoto.dto.MisResultadosDto
import com.pikafit.movil.core.datos.remoto.dto.PaseDto
import com.pikafit.movil.core.datos.remoto.dto.PerfilDto
import com.pikafit.movil.core.datos.remoto.dto.PeticionPerfil
import com.pikafit.movil.core.datos.remoto.dto.PuntoRutaDto
import com.pikafit.movil.core.datos.remoto.dto.RecomendacionDto
import com.pikafit.movil.core.datos.remoto.dto.RutinaDetalleDto
import com.pikafit.movil.core.datos.remoto.dto.RutinaResumenDto
import com.pikafit.movil.core.datos.remoto.dto.SocioDto
import com.pikafit.movil.core.dominio.modelo.ArchivoResultado
import com.pikafit.movil.core.dominio.modelo.Atencion
import com.pikafit.movil.core.dominio.modelo.Aviso
import com.pikafit.movil.core.dominio.modelo.CambiosPerfil
import com.pikafit.movil.core.dominio.modelo.CatalogoRutinas
import com.pikafit.movil.core.dominio.modelo.ClinicaResumen
import com.pikafit.movil.core.dominio.modelo.ClinicasCercanas
import com.pikafit.movil.core.dominio.modelo.ComoLlegar
import com.pikafit.movil.core.dominio.modelo.Comunicado
import com.pikafit.movil.core.dominio.modelo.DetalleClinica
import com.pikafit.movil.core.dominio.modelo.DiaHorario
import com.pikafit.movil.core.dominio.modelo.EjercicioRutina
import com.pikafit.movil.core.dominio.modelo.Indicacion
import com.pikafit.movil.core.dominio.modelo.Medio
import com.pikafit.movil.core.dominio.modelo.Membresia
import com.pikafit.movil.core.dominio.modelo.MisResultados
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.dominio.modelo.OpcionRuta
import com.pikafit.movil.core.dominio.modelo.OrigenClinicas
import com.pikafit.movil.core.dominio.modelo.PaginaComunicados
import com.pikafit.movil.core.dominio.modelo.Pase
import com.pikafit.movil.core.dominio.modelo.Perfil
import com.pikafit.movil.core.dominio.modelo.Punto
import com.pikafit.movil.core.dominio.modelo.PuntoRuta
import com.pikafit.movil.core.dominio.modelo.Recomendacion
import com.pikafit.movil.core.dominio.modelo.RutinaDetalle
import com.pikafit.movil.core.dominio.modelo.RutinaResumen
import com.pikafit.movil.core.dominio.modelo.Socio
import com.pikafit.movil.core.dominio.modelo.TipoComunicado
import com.pikafit.movil.core.dominio.modelo.TipoMedio
import java.time.Instant
import java.time.OffsetDateTime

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

// Rutinas y pase

private fun medio(url: String?, tipo: String?): Medio? = url?.takeIf { it.isNotBlank() }?.let {
    Medio(
        url = it,
        tipo = when (tipo) {
            "video" -> TipoMedio.Video
            "gif" -> TipoMedio.Gif
            else -> TipoMedio.Foto
        },
    )
}

fun RutinaResumenDto.aDominio() = RutinaResumen(
    codigo = codigo,
    nombre = nombre,
    objetivo = Objetivo.de(objetivo),
    objetivoTexto = objetivoTexto,
    nivelTexto = nivelTexto,
    duracionMinutos = duracionMinutos,
    ejercicios = ejercicios,
    portada = medio(portadaUrl, portadaTipo),
    recomendada = estado == RECOMENDADA,
    motivo = motivo?.takeIf { it.isNotBlank() },
)

fun CatalogoRutinasDto.aDominio() = CatalogoRutinas(analizada = analizada, rutinas = rutinas.map { it.aDominio() })

fun RutinaDetalleDto.aDominio() = RutinaDetalle(
    codigo = codigo,
    nombre = nombre,
    descripcion = descripcion?.takeIf { it.isNotBlank() },
    objetivoTexto = objetivoTexto,
    nivelTexto = nivelTexto,
    duracionMinutos = duracionMinutos,
    portada = medio(portadaUrl, portadaTipo),
    recomendada = estado == RECOMENDADA,
    motivo = motivo?.takeIf { it.isNotBlank() },
    ejercicios = ejercicios.map { ejercicio ->
        EjercicioRutina(
            nombre = ejercicio.nombre,
            maquina = ejercicio.maquina?.takeIf { it.isNotBlank() },
            // Sin medio propio, la foto de la máquina de su sede
            medio = medio(ejercicio.medioUrl, ejercicio.medioTipo) ?: medio(ejercicio.maquinaFotoUrl, "foto"),
            series = ejercicio.series,
            repeticiones = ejercicio.repeticiones,
            descansoSegundos = ejercicio.descansoSegundos,
        )
    },
)

fun RecomendacionDto.aDominio() = Recomendacion(
    disponible = disponible,
    conResultados = conResultados,
    desactualizada = desactualizada,
    resumen = resumen,
    cuidados = cuidados,
    objetivo = Objetivo.de(objetivo),
    recomendadas = recomendadas.map { it.aDominio() },
)

/**
 * Vence a los segundos que dura contados con el reloj del celular: si se usara la hora del servidor, un reloj
 * adelantado o atrasado lo daría por vencido al llegar y se pediría uno tras otro.
 */
fun PaseDto.aDominio() = Pase(
    qr = qr,
    expiraEnMs = System.currentTimeMillis() + (if (segundos > 0) segundos else SEGUNDOS_PASE) * MILISEGUNDOS,
)

/** Lo que dura un pase si el servidor no lo dice. */
private const val SEGUNDOS_PASE = 60L

private const val MILISEGUNDOS = 1_000L

private const val RECOMENDADA = "recomendada"

// Comunicados y perfil

/** "2026-11-25T14:03:00Z" (o con su zona) → milisegundos; null si no se entiende. */
private fun instante(texto: String?): Long? = texto?.let {
    runCatching { Instant.parse(it).toEpochMilli() }
        .recoverCatching { _ -> OffsetDateTime.parse(it).toInstant().toEpochMilli() }
        .getOrNull()
}

fun ComunicadoDto.aDominio() = Comunicado(
    identificador = identificador,
    titulo = titulo,
    mensaje = mensaje,
    tipo = TipoComunicado.de(tipo),
    tipoTexto = tipoTexto,
    fotoUrl = fotoUrl?.takeIf { it.isNotBlank() },
    publicadoEnMs = instante(publicadoEn),
    fechaTexto = fechaTexto,
)

fun ComunicadosDto.aDominio() = PaginaComunicados(pagina = pagina, hayMas = hayMas, comunicados = comunicados.map { it.aDominio() })

fun PerfilDto.aDominio() = Perfil(
    identificador = identificador,
    nombres = nombres,
    apellidos = apellidos,
    correo = correo,
    telefono = telefono?.takeIf { it.isNotBlank() },
    sede = sede?.nombre?.takeIf { it.isNotBlank() },
    membresia = membresia?.let { Membresia(plan = it.plan?.takeIf { plan -> plan.isNotBlank() }, vigente = it.vigente) },
    fechaNacimiento = fechaNacimiento,
    pesoKg = pesoKg,
    alturaCm = alturaCm,
    imc = imc,
    objetivo = Objetivo.de(objetivo),
    alergias = alergias?.takeIf { it.isNotBlank() },
    fotoUrl = fotoUrl?.takeIf { it.isNotBlank() },
)

fun CambiosPerfil.aDto() = PeticionPerfil(
    telefono = telefono,
    fechaNacimiento = fechaNacimiento,
    pesoKg = pesoKg,
    alturaCm = alturaCm,
    objetivo = objetivo?.clave,
    alergias = alergias,
)
