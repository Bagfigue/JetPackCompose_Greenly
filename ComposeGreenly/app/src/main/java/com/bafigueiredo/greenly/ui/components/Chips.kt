package com.bafigueiredo.greenly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bafigueiredo.greenly.domain.StatusPlanta
import com.bafigueiredo.greenly.ui.theme.ChipLocalFundo
import com.bafigueiredo.greenly.ui.theme.StatusAtencaoBorda
import com.bafigueiredo.greenly.ui.theme.StatusAtencaoFundo
import com.bafigueiredo.greenly.ui.theme.StatusCriticoBorda
import com.bafigueiredo.greenly.ui.theme.StatusCriticoFundo
import com.bafigueiredo.greenly.ui.theme.StatusSaudavelBorda
import com.bafigueiredo.greenly.ui.theme.TextoPrimario

/** Etiqueta de texto com bordas arredondadas (tags da planta, local, status). */
@Composable
fun ChipTexto(
    texto: String,
    modifier: Modifier = Modifier,
    fundo: Color = Color.Transparent,
    borda: Color = TextoPrimario,
    raio: Int = 20
) {
    val forma = RoundedCornerShape(raio.dp)
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        color = TextoPrimario,
        modifier = modifier
            .background(fundo, forma)
            .border(1.dp, borda, forma)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun ChipStatus(status: StatusPlanta, modifier: Modifier = Modifier) {
    val (fundo, borda) = when (status) {
        StatusPlanta.SAUDAVEL -> Color.Transparent to StatusSaudavelBorda
        StatusPlanta.ATENCAO -> StatusAtencaoFundo to StatusAtencaoBorda
        StatusPlanta.CRITICO -> StatusCriticoFundo to StatusCriticoBorda
    }
    ChipTexto(stringResource(status.rotuloRes()), modifier, fundo, borda, raio = 8)
}

@Composable
fun ChipLocal(local: String, modifier: Modifier = Modifier) {
    ChipTexto(local, modifier, ChipLocalFundo, ChipLocalFundo, raio = 8)
}
