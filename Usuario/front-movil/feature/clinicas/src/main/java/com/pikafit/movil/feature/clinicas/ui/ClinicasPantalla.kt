package com.pikafit.movil.feature.clinicas.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.pikafit.movil.core.dominio.modelo.ClinicaResumen
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.Boton
import com.pikafit.movil.core.ui.componentes.Carrusel
import com.pikafit.movil.core.ui.componentes.Celebracion
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.plataforma.LocalEscanerCodigo
import com.pikafit.movil.core.ui.plataforma.rememberPedirUbicacion
import com.pikafit.movil.core.ui.plataforma.tienePermisoUbicacion
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.clinicas.presentacion.ClinicasEstado
import com.pikafit.movil.feature.clinicas.presentacion.ClinicasEvento
import com.pikafit.movil.feature.clinicas.presentacion.ClinicasViewModel
import com.pikafit.movil.feature.clinicas.presentacion.Orden
import com.pikafit.movil.feature.clinicas.ui.componentes.AvisoCambio
import com.pikafit.movil.feature.clinicas.ui.componentes.BarraClinicas
import com.pikafit.movil.feature.clinicas.ui.componentes.CargaResultados
import com.pikafit.movil.feature.clinicas.ui.componentes.ProgresoChequeo
import com.pikafit.movil.feature.clinicas.ui.componentes.RayoPartido
import com.pikafit.movil.feature.clinicas.ui.componentes.TarjetaClinica
import kotlinx.coroutines.launch

/**
 * Une el ViewModel con la pantalla y con la plataforma: revisa el permiso de ubicación, abre el escáner de QR y el
 * selector de PDF, y le pasa al ViewModel solo lo que eligió el socio.
 */
@Composable
fun ClinicasRuta(
    relleno: PaddingValues,
    onAbrirClinica: (identificador: String) -> Unit,
    onIrAlEspacio: () -> Unit,
    viewModel: ClinicasViewModel = hiltViewModel(),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val escaner = LocalEscanerCodigo.current
    val alcance = rememberCoroutineScope()
    val ciclo = LocalLifecycleOwner.current

    val pedirUbicacion = rememberPedirUbicacion(onRespuesta = viewModel::permisoUbicacion)
    val elegirPdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { elegidos ->
        viewModel.subirResultados(elegidos.map { it.toString() })
    }

    // El permiso se pide al entrar (una vez, junto con el de avisos); aquí solo se revisa al volver a la pantalla
    LifecycleResumeEffect(viewModel) {
        viewModel.permisoUbicacion(tienePermisoUbicacion(contexto))
        onPauseOrDispose { }
    }
    // Lista, atención y ubicación solo mientras la pantalla está visible
    LaunchedEffect(viewModel, ciclo) {
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.vigilar() }
    }
    LaunchedEffect(viewModel) {
        viewModel.eventos.collect { evento ->
            when (evento) {
                ClinicasEvento.IrAlEspacio -> onIrAlEspacio()
            }
        }
    }

    ClinicasPantalla(
        estado = estado,
        relleno = relleno,
        acciones = AccionesClinicas(
            buscar = viewModel::buscar,
            ordenar = viewModel::cambiarOrden,
            pedirUbicacion = pedirUbicacion,
            conServicio = viewModel::cambiarConServicio,
            verTodas = viewModel::verTodas,
            reintentar = viewModel::reintentar,
            abrir = onAbrirClinica,
            pedirAtencion = viewModel::quererAtencion,
            cancelarAtencion = viewModel::cancelarAtencion,
            confirmarCambio = viewModel::confirmarCambio,
            cerrarCambio = viewModel::cerrarCambio,
            escanear = { alcance.launch { viewModel.qrLeido(escaner.escanear(contexto)) } },
            terminarCelebracion = viewModel::terminarCelebracion,
            elegirPdf = { elegirPdf.launch(arrayOf("application/pdf")) },
            cancelarSubida = viewModel::cancelarSubida,
            continuar = viewModel::continuar,
            cerrarAvisoSeguir = viewModel::cerrarAvisoSeguir,
        ),
    )
}

/** Lo que la pantalla puede pedir: un solo objeto en vez de una lista larga de parámetros. */
class AccionesClinicas(
    val buscar: (String) -> Unit,
    val ordenar: (Orden) -> Unit,
    val pedirUbicacion: () -> Unit,
    val conServicio: (Boolean) -> Unit,
    val verTodas: () -> Unit,
    val reintentar: () -> Unit,
    val abrir: (String) -> Unit,
    val pedirAtencion: (ClinicaResumen) -> Unit,
    val cancelarAtencion: () -> Unit,
    val confirmarCambio: () -> Unit,
    val cerrarCambio: () -> Unit,
    val escanear: () -> Unit,
    val terminarCelebracion: () -> Unit,
    val elegirPdf: () -> Unit,
    val cancelarSubida: () -> Unit,
    val continuar: () -> Unit,
    val cerrarAvisoSeguir: () -> Unit,
)

/** Inicio del socio: las clínicas afiliadas, su chequeo general y "Continuar" a su espacio. */
@Composable
fun ClinicasPantalla(estado: ClinicasEstado, relleno: PaddingValues, acciones: AccionesClinicas) {
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 48.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text(
                    "CHEQUEO GENERAL",
                    color = Colores.Primario,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                )
                TituloMarca("Clínicas afiliadas", modifier = Modifier.padding(top = 4.dp))
                Text(
                    text = estado.datos?.takeIf { it.clinicas.isNotEmpty() }?.mensaje
                        ?: "Elige una clínica, pide tu atención y acércate con tu DNI.",
                    color = Colores.TextoSecundario,
                    fontFamily = Figtree,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            ProgresoChequeo(actual = estado.pasoChequeo)
        }

        BarraClinicas(
            busqueda = estado.busqueda,
            onBuscar = acciones.buscar,
            orden = estado.orden,
            ubicacionPermitida = estado.ubicacionPermitida,
            onOrden = acciones.ordenar,
            onPedirUbicacion = acciones.pedirUbicacion,
            conServicio = estado.conServicio,
            onConServicio = acciones.conServicio,
            puedeEscanear = estado.atencionPendiente != null,
            destacarQr = estado.pasoChequeo == 2,
            onEscanear = acciones.escanear,
        )

        estado.errorAccion?.let { Alerta(texto = it) }

        ListaClinicas(estado, acciones)

        CargaResultados(
            estado = estado.subida,
            bloqueada = estado.debeAtenderse,
            limite = estado.limiteSubida,
            onElegir = acciones.elegirPdf,
            onCancelar = acciones.cancelarSubida,
        )

        // "Continuar": píldora centrada al final del chequeo, con la flecha después del texto
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Boton(
                texto = "Continuar",
                onClick = acciones.continuar,
                compacto = true,
                iconoFinal = R.drawable.ic_chevron,
                modifier = Modifier.widthIn(min = 280.dp),
            )
        }
    }

    estado.cambio?.let { cambio ->
        AvisoCambio(
            desde = cambio.desde,
            hacia = cambio.hacia.nombre,
            onConfirmar = acciones.confirmarCambio,
            onCerrar = acciones.cerrarCambio,
        )
    }
    if (estado.avisoSeguir) {
        RayoPartido(
            titulo = "¡Aún no puedes continuar!",
            mensaje = if (estado.debeAtenderse) {
                "Primero pide tu atención en una clínica afiliada y escanea el QR de su recepción."
            } else {
                "Sube en PDF los resultados que te entregó la clínica."
            },
            onCerrar = acciones.cerrarAvisoSeguir,
        )
    }
    estado.celebracion?.let { Celebracion(it.titulo, it.detalle, acciones.terminarCelebracion) }
}

@Composable
private fun ListaClinicas(estado: ClinicasEstado, acciones: AccionesClinicas) {
    val datos = estado.datos
    when {
        datos == null && estado.errorCarga != null -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Alerta(texto = estado.errorCarga.orEmpty())
            Boton("Reintentar", acciones.reintentar, compacto = true)
        }
        datos == null -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .background(Colores.Superficie, RoundedCornerShape(Medidas.RadioLg)),
        )
        // Ninguna coincide con la búsqueda o los filtros (o aún no hay clínicas): el motivo lo da el back
        datos.clinicas.isEmpty() -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .bordePunteado(Colores.Borde, Medidas.RadioLg)
                .padding(horizontal = 20.dp, vertical = 48.dp),
        ) {
            Text(datos.mensaje, color = Colores.TextoSecundario, fontFamily = Figtree, fontSize = 14.sp, textAlign = TextAlign.Center)
            if (estado.filtrando) Boton("Ver todas las clínicas", acciones.verTodas, compacto = true)
        }
        // La más cercana al centro y las demás a ambos lados
        else -> Carrusel(
            cantidad = datos.clinicas.size,
            etiqueta = "Clínicas afiliadas",
            reinicio = datos.clinicas.firstOrNull()?.identificador,
        ) { indice, alCentro ->
            val clinica = datos.clinicas[indice]
            val pendiente = estado.atencionPendiente
            TarjetaClinica(
                clinica = clinica,
                origen = datos.origen,
                alCentro = alCentro,
                masCercana = indice == 0 && estado.masCercanaArriba,
                atencionAqui = pendiente?.clinicaIdentificador == clinica.identificador,
                pidiendo = estado.pidiendo == clinica.identificador,
                cancelando = estado.cancelando,
                ocupado = estado.pidiendo != null,
                onAbrir = { acciones.abrir(clinica.identificador) },
                onPedirAtencion = { acciones.pedirAtencion(clinica) },
                onCancelarAtencion = acciones.cancelarAtencion,
            )
        }
    }
}

/** Borde de rayas, como el "vacío" de la web (border: 1px dashed). */
private fun Modifier.bordePunteado(color: Color, radio: Dp) = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radio.toPx()),
        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}
