package com.pikafit.movil.core.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pikafit.movil.core.ui.tema.Colores
import com.pikafit.movil.core.ui.tema.Medidas

/**
 * Botón que abre un panel debajo, como el desplegable de la web ("Cerca de mí", "Filtros"). Se resalta mientras
 * está abierto o si hay algo elegido (marcado). El contenido recibe cerrar() para las opciones que lo cierran.
 */
@Composable
fun Desplegable(
    etiqueta: String,
    modifier: Modifier = Modifier,
    marcado: Boolean = false,
    boton: @Composable RowScope.() -> Unit,
    contenido: @Composable (cerrar: () -> Unit) -> Unit,
) {
    var abierto by rememberSaveable { mutableStateOf(false) }
    val forma = RoundedCornerShape(Medidas.RadioMd)
    val activo = abierto || marcado
    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .height(44.dp)
                .clip(forma)
                .background(Colores.Superficie, forma)
                .border(BorderStroke(1.dp, if (activo) Colores.PrimarioBorde else Colores.BordeSuave), forma)
                .clickable(role = Role.Button) { abierto = !abierto }
                .semantics { contentDescription = etiqueta }
                .padding(horizontal = 16.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides if (activo) Colores.TextoFuerte else Colores.TextoSuave) {
                boton()
            }
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false },
            shape = forma,
            containerColor = Colores.SuperficieElevada,
            border = BorderStroke(1.dp, Colores.Borde),
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.widthIn(min = 240.dp, max = 320.dp).padding(horizontal = 8.dp),
            ) {
                contenido { abierto = false }
            }
        }
    }
}
