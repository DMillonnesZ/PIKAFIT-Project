package com.pikafit.movil.feature.perfil.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.pikafit.movil.core.dominio.modelo.Perfil
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.BarlowCondensed
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Medidas
import java.util.Locale

/** Clasificación de la OMS para el IMC. */
private fun clasificarImc(imc: Double): String = when {
    imc < 18.5 -> "Bajo peso"
    imc < 25 -> "Normal"
    imc < 30 -> "Sobrepeso"
    else -> "Obesidad"
}

private fun numero(valor: Double): String =
    if (valor % 1.0 == 0.0) valor.toInt().toString() else String.format(Locale.ROOT, "%.1f", valor)

/** Tarjeta del socio, como en la web: foto con el anillo amarillo, nombre, plan, sede y sus medidas. */
@Composable
fun TarjetaSocio(
    perfil: Perfil,
    subiendoFoto: Boolean,
    fotoLista: Boolean,
    errorFoto: String?,
    onCambiarFoto: () -> Unit,
    onQuitarFoto: () -> Unit,
) {
    val forma = RoundedCornerShape(Medidas.RadioLg)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Colores.Superficie, forma)
            .border(BorderStroke(1.dp, Colores.BordeSuave), forma)
            .padding(start = 20.dp, end = 20.dp, top = 32.dp, bottom = 24.dp),
    ) {
        Avatar(perfil, subiendoFoto, fotoLista, onCambiarFoto)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .alpha(if (subiendoFoto) 0.5f else 1f)
                    .clip(CircleShape)
                    .border(BorderStroke(1.dp, Colores.PrimarioBorde), CircleShape)
                    .clickable(enabled = !subiendoFoto, role = Role.Button, onClick = onCambiarFoto)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(painterResource(R.drawable.ic_camara), contentDescription = null, tint = Colores.TextoFuerte, modifier = Modifier.size(16.dp))
                Text(if (subiendoFoto) "Subiendo…" else "Cambiar foto", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            if (perfil.fotoUrl != null && !subiendoFoto) {
                Text(
                    "Quitar",
                    color = Colores.TextoTenue,
                    fontFamily = Figtree,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onQuitarFoto).padding(8.dp),
                )
            }
        }
        errorFoto?.let { Text(it, color = Colores.ErrorTexto, fontFamily = Figtree, fontSize = 12.sp, textAlign = TextAlign.Center) }

        Text(
            "${perfil.nombres} ${perfil.apellidos}",
            color = Colores.TextoFuerte,
            fontFamily = Figtree,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            lineHeight = 30.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(perfil.correo, color = Colores.TextoSuave, fontFamily = Figtree, fontSize = 14.sp, textAlign = TextAlign.Center)
        perfil.membresia?.takeIf { it.plan != null }?.let { membresia ->
            val vigente = membresia.vigente
            Text(
                "Plan ${membresia.plan} • ${if (vigente) "Activo" else "Vencido"}",
                color = if (vigente) Colores.Primario else Colores.ErrorTexto,
                fontFamily = Figtree,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                modifier = Modifier
                    .background(if (vigente) Colores.PrimarioSuave else Colores.ErrorFondo, CircleShape)
                    .border(BorderStroke(1.dp, if (vigente) Colores.Primario else Colores.ErrorBorde), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 3.dp),
            )
        }
        perfil.sede?.let { sede ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_ubicacion), contentDescription = null, tint = Colores.Primario, modifier = Modifier.size(14.dp))
                Text(sede, color = Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }

        // Peso, altura, IMC y meta: cuatro fichas
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Medida("Peso", perfil.pesoKg?.let(::numero), "kg", modifier = Modifier.weight(1f))
                Medida("Altura", perfil.alturaCm?.toString(), "cm", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Medida(
                    "IMC",
                    perfil.imc?.let { String.format(Locale.ROOT, "%.1f", it) },
                    detalle = perfil.imc?.let(::clasificarImc),
                    modifier = Modifier.weight(1f),
                )
                Medida("Meta", perfil.objetivo?.texto, texto = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Foto (o iniciales) con el anillo amarillo; el lápiz abajo a la derecha y el check al subir una nueva. */
@Composable
private fun Avatar(perfil: Perfil, subiendoFoto: Boolean, fotoLista: Boolean, onCambiarFoto: () -> Unit) {
    Box(modifier = Modifier.size(136.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (subiendoFoto) 0.55f else 1f)
                .border(BorderStroke(3.dp, Colores.Primario), CircleShape)
                .padding(8.dp)
                .clip(CircleShape)
                .background(Colores.Primario),
        ) {
            val foto = perfil.fotoUrl
            if (foto != null) {
                AsyncImage(model = foto, contentDescription = "Tu foto", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(
                    "${perfil.nombres.take(1)}${perfil.apellidos.take(1)}".uppercase(),
                    color = Colores.TextoSobrePrimario,
                    fontFamily = BarlowCondensed,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Black,
                    fontSize = 42.sp,
                )
            }
        }
        AnimatedVisibility(
            visible = fotoLista,
            enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 6.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .background(Colores.Superficie, CircleShape)
                    .padding(3.dp)
                    .background(Colores.Exito, CircleShape),
            ) {
                Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Colores.TextoSobrePrimario, modifier = Modifier.size(18.dp))
            }
        }
        if (!fotoLista) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 4.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Colores.Superficie, CircleShape)
                    .padding(3.dp)
                    .background(Colores.Fondo, CircleShape)
                    .clickable(enabled = !subiendoFoto, role = Role.Button, onClickLabel = "Cambiar foto", onClick = onCambiarFoto),
            ) {
                Icon(painterResource(R.drawable.ic_lapiz), contentDescription = "Cambiar foto", tint = Colores.Primario, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Una ficha de la tarjeta (peso, altura, IMC, meta). */
@Composable
private fun Medida(
    etiqueta: String,
    valor: String?,
    unidad: String? = null,
    detalle: String? = null,
    texto: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val forma = RoundedCornerShape(Medidas.RadioMd)
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .background(Colores.Fondo, forma)
            .border(BorderStroke(1.dp, Colores.Borde), forma)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(etiqueta.uppercase(), color = Colores.Primario, fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, letterSpacing = 0.7.sp)
        if (texto) {
            Text(valor ?: "—", color = Colores.TextoFuerte, fontFamily = Figtree, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 22.sp)
        } else {
            Text(
                buildAnnotatedString {
                    append(valor ?: "—")
                    if (valor != null && unidad != null) {
                        withStyle(SpanStyle(fontFamily = Figtree, fontStyle = FontStyle.Normal, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)) {
                            append(" $unidad")
                        }
                    }
                },
                color = Colores.TextoFuerte,
                fontFamily = BarlowCondensed,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                lineHeight = 30.sp,
            )
        }
        detalle?.let { Text(it, color = Colores.TextoSuave, fontFamily = Figtree, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
    }
}
