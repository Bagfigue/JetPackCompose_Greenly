package com.bafigueiredo.greenly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.ui.theme.TextoPrimario
import com.bafigueiredo.greenly.ui.theme.VerdeContador

/** Caixinha com número + rótulo (ex.: "3 / Saudável"), lida como "Saudável: 3". */
@Composable
fun ContadorStatus(
    valor: Int,
    rotulo: String,
    modifier: Modifier = Modifier
) {
    val descricao = stringResource(R.string.a11y_contador, rotulo, valor)
    Column(
        modifier = modifier
            .background(VerdeContador, RoundedCornerShape(16.dp))
            .heightIn(min = 72.dp)
            .semantics(mergeDescendants = true) { contentDescription = descricao }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = valor.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = com.bafigueiredo.greenly.ui.theme.JetBrainsMono),
            color = TextoPrimario
        )
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            color = TextoPrimario,
            textAlign = TextAlign.Center
        )
    }
}
