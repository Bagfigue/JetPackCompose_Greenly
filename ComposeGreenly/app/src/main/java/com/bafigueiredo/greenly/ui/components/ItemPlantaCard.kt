package com.bafigueiredo.greenly.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.StatusPlanta

/**
 * Linha da lista de plantas: foto, nome, status e local. O item inteiro é um único alvo de toque
 * e é lido como uma frase só pelos leitores de tela ("Samambaia, status Saudável, em Sala").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemPlantaCard(
    planta: Planta,
    status: StatusPlanta,
    aoClicar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val local = planta.local.orEmpty()
    val descricao = stringResource(R.string.a11y_item_planta, planta.nome, stringResource(status.rotuloRes()), local)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = stringResource(R.string.a11y_abrir_detalhes), onClick = aoClicar)
            .semantics(mergeDescendants = true) { contentDescription = descricao }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ImagemDaPlanta(
            imagem = planta.imagem,
            contentDescription = null,
            modifier = Modifier
                .size(width = 84.dp, height = 120.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = planta.nome,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChipStatus(status)
                if (local.isNotEmpty()) ChipLocal(local)
            }
        }
    }
}
