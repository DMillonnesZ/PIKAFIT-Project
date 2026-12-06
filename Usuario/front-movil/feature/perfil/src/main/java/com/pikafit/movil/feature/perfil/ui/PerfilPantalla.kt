package com.pikafit.movil.feature.perfil.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pikafit.movil.core.dominio.modelo.Objetivo
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.componentes.Alerta
import com.pikafit.movil.core.ui.componentes.CampoContrasena
import com.pikafit.movil.core.ui.componentes.TituloMarca
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import com.pikafit.movil.feature.perfil.presentacion.EstadoGuardado
import com.pikafit.movil.feature.perfil.presentacion.Formulario
import com.pikafit.movil.feature.perfil.presentacion.FormularioContrasena
import com.pikafit.movil.feature.perfil.presentacion.PerfilEstado
import com.pikafit.movil.feature.perfil.presentacion.PerfilViewModel
import com.pikafit.movil.feature.perfil.ui.componentes.BotonGuardar
import com.pikafit.movil.feature.perfil.ui.componentes.CampoPerfil
import com.pikafit.movil.feature.perfil.ui.componentes.CampoTextoPerfil
import com.pikafit.movil.feature.perfil.ui.componentes.TarjetaSocio
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PerfilRuta(relleno: PaddingValues, viewModel: PerfilViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val elegirFoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { viewModel.subirFoto(it.toString()) }
    }
    PerfilPantalla(
        estado = estado,
        relleno = relleno,
        acciones = AccionesPerfil(
            cambiar = viewModel::cambiar,
            guardar = viewModel::guardar,
            elegirFoto = { elegirFoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            quitarFoto = viewModel::quitarFoto,
            abrirContrasena = viewModel::abrirContrasena,
            cerrarContrasena = viewModel::cerrarContrasena,
            cambiarContrasena = viewModel::cambiarContrasena,
            guardarContrasena = viewModel::guardarContrasena,
        ),
    )
}

class AccionesPerfil(
    val cambiar: ((Formulario) -> Formulario) -> Unit,
    val guardar: () -> Unit,
    val elegirFoto: () -> Unit,
    val quitarFoto: () -> Unit,
    val abrirContrasena: () -> Unit,
    val cerrarContrasena: () -> Unit,
    val cambiarContrasena: ((FormularioContrasena) -> FormularioContrasena) -> Unit,
    val guardarContrasena: () -> Unit,
)

/** Mi perfil, como en la web: la tarjeta del socio, sus datos y la contraseña. */
@Composable
fun PerfilPantalla(estado: PerfilEstado, relleno: PaddingValues, acciones: AccionesPerfil) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Colores.Fondo)
            .padding(relleno)
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
    ) {
        Column(modifier = Modifier.padding(bottom = 8.dp)) {
            Text("TU CUENTA", color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 1.4.sp)
            TituloMarca("Mi perfil", modifier = Modifier.padding(top = 4.dp))
        }
        val perfil = estado.perfil
        if (perfil == null) {
            if (estado.error != null) {
                Alerta(texto = estado.error)
            } else {
                Text("Cargando tu perfil…", color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
            }
            return@Column
        }
        TarjetaSocio(
            perfil = perfil,
            subiendoFoto = estado.subiendoFoto,
            fotoLista = estado.fotoLista,
            errorFoto = estado.errorFoto,
            onCambiarFoto = acciones.elegirFoto,
            onQuitarFoto = acciones.quitarFoto,
        )
        MisDatos(estado, acciones)
        Contrasena(estado.contrasena, acciones)
    }
}

@Composable
private fun Bloque(contenido: @Composable () -> Unit) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.BordeSuave), forma)
            .padding(horizontal = 16.dp, vertical = 20.dp),
    ) { contenido() }
}

@Composable
private fun TituloBloque(titulo: String, ayuda: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
        Text(ayuda, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp)
    }
}

/** Lo que él completa (nombre, correo y sede los registra el panel y están en la tarjeta). */
@Composable
private fun MisDatos(estado: PerfilEstado, acciones: AccionesPerfil) {
    val formulario = estado.formulario
    Bloque {
        TituloBloque("Mis datos", "Se llenan con los datos de tus resultados; completa o corrige lo que falte.")
        CampoTextoPerfil(
            etiqueta = "Teléfono",
            icono = R.drawable.ic_telefono,
            valor = formulario.telefono,
            onCambiar = { texto -> acciones.cambiar { it.copy(telefono = Formulario.soloNueveDigitos(texto)) } },
            error = estado.errorDe(PerfilEstado.TELEFONO),
            marcador = "987654321",
            teclado = KeyboardType.Phone,
            prefijo = "+51",
        )
        CampoFecha(formulario.fechaNacimiento, estado.errorDe(PerfilEstado.FECHA)) { fecha ->
            acciones.cambiar { it.copy(fechaNacimiento = fecha) }
        }
        CampoTextoPerfil(
            etiqueta = "Peso (kg)",
            icono = R.drawable.ic_balanza,
            valor = formulario.pesoKg,
            onCambiar = { texto -> acciones.cambiar { it.copy(pesoKg = Formulario.soloPeso(texto)) } },
            error = estado.errorDe(PerfilEstado.PESO),
            marcador = "64",
            teclado = KeyboardType.Decimal,
        )
        CampoTextoPerfil(
            etiqueta = "Altura (cm)",
            icono = R.drawable.ic_regla,
            valor = formulario.alturaCm,
            onCambiar = { texto -> acciones.cambiar { it.copy(alturaCm = Formulario.soloAltura(texto)) } },
            error = estado.errorDe(PerfilEstado.ALTURA),
            marcador = "168",
            teclado = KeyboardType.Number,
        )
        CampoObjetivo(formulario, estado.errorDe(PerfilEstado.OBJETIVO), acciones)
        CampoTextoPerfil(
            etiqueta = "Alergias o restricciones",
            icono = R.drawable.ic_escudo,
            valor = formulario.alergias,
            onCambiar = { texto -> acciones.cambiar { it.copy(alergias = texto.take(MAXIMO_ALERGIAS)) } },
            error = estado.errorDe(PerfilEstado.ALERGIAS),
            marcador = "Ninguna",
        )
        estado.errorGeneral?.let { Alerta(texto = it) }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            BotonGuardar(
                texto = "Guardar cambios",
                estado = estado.guardado,
                habilitado = estado.cambiado,
                onClick = acciones.guardar,
            )
        }
    }
}

private const val MAXIMO_ALERGIAS = 300
private val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.Builder().setLanguage("es").build())

/** Fecha de nacimiento: se elige en el calendario (no puede ser futura). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoFecha(fecha: String, error: String?, onElegir: (String) -> Unit) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    val elegida = runCatching { LocalDate.parse(fecha) }.getOrNull()
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(Medidas.RadioMd))
            .clickable(role = Role.Button, onClickLabel = "Elegir tu fecha de nacimiento") { abierto = true },
    ) {
        CampoPerfil(etiqueta = "Fecha de nacimiento", icono = R.drawable.ic_calendario, error = error) {
            Text(
                elegida?.format(FORMATO_FECHA) ?: "Elige tu fecha",
                color = if (elegida != null) Colores.TextoFuerte else Colores.TextoPlaceholder,
                fontFamily = Figtree,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f).padding(vertical = 14.dp),
            )
        }
    }
    if (!abierto) return
    val hoy = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val calendario = rememberDatePickerState(
        initialSelectedDateMillis = elegida?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= hoy
        },
    )
    val colores = DatePickerDefaults.colors(
        containerColor = Colores.SuperficieElevada,
        titleContentColor = Colores.TextoSuave,
        headlineContentColor = Colores.TextoFuerte,
        weekdayContentColor = Colores.TextoSuave,
        subheadContentColor = Colores.TextoSuave,
        yearContentColor = Colores.Texto,
        currentYearContentColor = Colores.Primario,
        selectedYearContainerColor = Colores.Primario,
        selectedYearContentColor = Colores.TextoSobrePrimario,
        dayContentColor = Colores.Texto,
        selectedDayContainerColor = Colores.Primario,
        selectedDayContentColor = Colores.TextoSobrePrimario,
        todayContentColor = Colores.Primario,
        todayDateBorderColor = Colores.Primario,
    )
    DatePickerDialog(
        onDismissRequest = { abierto = false },
        confirmButton = {
            TextButton(onClick = {
                calendario.selectedDateMillis?.let { milis ->
                    onElegir(Instant.ofEpochMilli(milis).atZone(ZoneOffset.UTC).toLocalDate().toString())
                }
                abierto = false
            }) { Text("Listo", color = Colores.Primario, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = { abierto = false }) { Text("Cancelar", color = Colores.TextoSuave) }
        },
        colors = colores,
    ) {
        DatePicker(state = calendario, colors = colores)
    }
}

/** Objetivo principal: se elige de la lista (los mismos del catálogo de rutinas). */
@Composable
private fun CampoObjetivo(formulario: Formulario, error: String?, acciones: AccionesPerfil) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(Medidas.RadioMd))
                .clickable(role = Role.DropdownList) { abierto = true },
        ) {
            CampoPerfil(etiqueta = "Objetivo principal", icono = R.drawable.ic_diana, error = error, enfocado = abierto) {
                Text(
                    formulario.objetivo?.texto ?: "Elige tu objetivo",
                    color = if (formulario.objetivo != null) Colores.TextoFuerte else Colores.TextoPlaceholder,
                    fontFamily = Figtree,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                )
                Icon(
                    painterResource(R.drawable.ic_chevron),
                    contentDescription = null,
                    tint = Colores.TextoSuave,
                    modifier = Modifier.size(16.dp).rotate(90f),
                )
            }
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false },
            containerColor = Colores.SuperficieElevada,
            border = BorderStroke(1.dp, Colores.Borde),
            shape = RoundedCornerShape(Medidas.RadioMd),
        ) {
            DropdownMenuItem(
                text = { Text("Sin elegir", color = Colores.TextoSuave, fontFamily = Figtree) },
                onClick = {
                    acciones.cambiar { it.copy(objetivo = null) }
                    abierto = false
                },
            )
            Objetivo.entries.forEach { opcion ->
                DropdownMenuItem(
                    text = {
                        Text(
                            opcion.texto,
                            color = if (opcion == formulario.objetivo) Colores.Primario else Colores.TextoFuerte,
                            fontFamily = Figtree,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    onClick = {
                        acciones.cambiar { it.copy(objetivo = opcion) }
                        abierto = false
                    },
                )
            }
        }
    }
}

/** Contraseña: una fila con su candado y "Cambiar"; al tocarlo se abre el formulario. */
@Composable
private fun Contrasena(formulario: FormularioContrasena, acciones: AccionesPerfil) {
    Bloque {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(Colores.Fondo, CircleShape)
                    .border(BorderStroke(1.dp, Colores.PrimarioBorde), CircleShape),
            ) {
                Icon(painterResource(R.drawable.ic_candado), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(20.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                TituloBloque("Contraseña", "Actualiza tu contraseña para mantener tu cuenta segura.")
            }
            if (!formulario.abierto) {
                Text(
                    "Cambiar",
                    color = Colores.Primario,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(BorderStroke(1.5.dp, Colores.Primario), CircleShape)
                        .clickable(role = Role.Button, onClick = acciones.abrirContrasena)
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        AnimatedVisibility(visible = formulario.abierto, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                formulario.errorGeneral?.let { Alerta(texto = it) }
                CampoContrasena(
                    etiqueta = "Contraseña actual",
                    valor = formulario.actual,
                    onCambiar = { texto -> acciones.cambiarContrasena { it.copy(actual = texto) } },
                    error = formulario.errorActual,
                    accionTeclado = ImeAction.Next,
                )
                CampoContrasena(
                    etiqueta = "Nueva contraseña",
                    valor = formulario.nueva,
                    onCambiar = { texto -> acciones.cambiarContrasena { it.copy(nueva = texto) } },
                    error = formulario.errorNueva,
                    pista = "Mínimo 8 caracteres, no solo números",
                    accionTeclado = ImeAction.Next,
                )
                CampoContrasena(
                    etiqueta = "Confirmar contraseña",
                    valor = formulario.confirmacion,
                    onCambiar = { texto -> acciones.cambiarContrasena { it.copy(confirmacion = texto) } },
                    error = formulario.errorConfirmacion,
                    pista = "Vuelve a escribir la nueva contraseña",
                    onAccion = acciones.guardarContrasena,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Cancelar",
                        color = Colores.TextoTenue,
                        fontFamily = Figtree,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable(enabled = formulario.guardado == EstadoGuardado.Listo, role = Role.Button, onClick = acciones.cerrarContrasena)
                            .padding(8.dp),
                    )
                    BotonGuardar(
                        texto = "Cambiar contraseña",
                        estado = formulario.guardado,
                        habilitado = true,
                        onClick = acciones.guardarContrasena,
                    )
                }
            }
        }
    }
}
