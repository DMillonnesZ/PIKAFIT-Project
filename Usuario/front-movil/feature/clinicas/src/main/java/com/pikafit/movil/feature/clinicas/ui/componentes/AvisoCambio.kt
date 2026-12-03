package com.pikafit.movil.feature.clinicas.ui.componentes

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.pikafit.movil.core.ui.R
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree

/** Pedir la atención en otra clínica cancela la anterior: se confirma antes. */
@Composable
fun AvisoCambio(desde: String, hacia: String, onConfirmar: () -> Unit, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        containerColor = Colores.SuperficieElevada,
        icon = { Icon(painterResource(R.drawable.ic_ruta), contentDescription = null, tint = Colores.Primario) },
        title = { Text("¿Cambiar de clínica?", fontFamily = Figtree, fontWeight = FontWeight.ExtraBold, color = Colores.TextoFuerte) },
        text = {
            Text(
                text = buildAnnotatedString {
                    append("Se cancelará tu atención en ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Colores.TextoFuerte)) { append(desde) }
                    append(" y se pedirá en ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Colores.TextoFuerte)) { append(hacia) }
                    append(".")
                },
                color = Colores.TextoSuave,
                fontFamily = Figtree,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text("Sí, cambiar", color = Colores.Primario, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("No, mantener", color = Colores.TextoSuave, fontWeight = FontWeight.Bold) }
        },
    )
}
