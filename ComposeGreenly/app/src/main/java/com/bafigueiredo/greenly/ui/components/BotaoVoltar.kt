package com.bafigueiredo.greenly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.ui.theme.TextoPrimario

/** Botão circular de voltar (48dp de área de toque), legível sobre fotos e sobre o fundo verde. */
@Composable
fun BotaoVoltar(aoClicar: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = aoClicar,
        modifier = modifier.background(Color(0x66000000), CircleShape)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_voltar),
            contentDescription = stringResource(R.string.voltar),
            tint = TextoPrimario
        )
    }
}
