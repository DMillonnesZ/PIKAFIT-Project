package com.pikafit.movil.feature.acceso.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Figtree
import com.pikafit.movil.core.ui.tema.Titulos

/** Título del acceso: "Acceso para socios" con la última palabra en amarillo y la barra amarilla a la izquierda. */
@Composable
fun TituloAcceso(
    resaltado: String,
    modifier: Modifier = Modifier,
    texto: String? = null,
    descripcion: AnnotatedString? = null,
    centrado: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = if (centrado) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!centrado) Box(modifier = Modifier.width(5.dp).height(30.dp).background(Colores.Primario))
            Text(
                text = buildAnnotatedString {
                    if (texto != null) withStyle(SpanStyle(color = Colores.TextoFuerte)) { append("$texto ") }
                    withStyle(SpanStyle(color = Colores.Primario)) { append(resaltado) }
                },
                style = Titulos.Grande,
                textAlign = if (centrado) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.semantics { heading() },
            )
        }
        if (descripcion != null) {
            Text(
                text = descripcion,
                color = Colores.TextoSuave,
                fontFamily = Figtree,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                textAlign = if (centrado) TextAlign.Center else TextAlign.Start,
            )
        }
    }
}

/** Atajo para una descripción sin negritas. */
fun descripcion(texto: String): AnnotatedString = AnnotatedString(texto)
