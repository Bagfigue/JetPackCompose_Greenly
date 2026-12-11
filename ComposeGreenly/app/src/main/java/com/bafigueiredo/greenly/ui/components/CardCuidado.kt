package com.bafigueiredo.greenly.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.Cuidado
import com.bafigueiredo.greenly.ui.theme.Lavanda
import com.bafigueiredo.greenly.ui.theme.TextoPrimario
import com.bafigueiredo.greenly.ui.theme.TextoSecundario
import com.bafigueiredo.greenly.ui.theme.VerdeFundo
import java.time.LocalDateTime

/**
 * Card de um cuidado (rega ou adubação): contagem regressiva, barra de progresso, sino de lembrete
 * e botão "Concluído".
 *
 * [agora] é uma LAMBDA lida só aqui dentro: assim, a cada segundo, apenas este card recompõe
 * (e não a tela inteira).
 */
@Composable
fun CardCuidado(
    titulo: String,
    cuidado: Cuidado,
    agora: () -> LocalDateTime,
    aoConcluir: () -> Unit,
    aoAlternarLembrete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val instante = agora()
    val contexto = LocalContext.current
    val tempo = contexto.formatarTempo(cuidado.tempoRestante(instante))
    val progresso = cuidado.progresso(instante)

    val descricaoSino = stringResource(
        if (cuidado.lembreteAtivo) R.string.lembrete_desativar else R.string.lembrete_ativar,
        titulo
    )
    val descricaoTempo = stringResource(R.string.a11y_tempo_restante, tempo)
    val descricaoProgresso = stringResource(R.string.a11y_progresso, progresso)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() }
            )
            // IconButton já tem alvo de toque de 48dp.
            IconButton(onClick = aoAlternarLembrete) {
                Icon(
                    painter = painterResource(R.drawable.ic_notificacao),
                    contentDescription = descricaoSino,
                    tint = if (cuidado.lembreteAtivo) Lavanda else TextoSecundario
                )
            }
        }

        Text(
            text = tempo,
            style = MaterialTheme.typography.titleMedium,
            color = TextoPrimario,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .semantics { stateDescription = descricaoTempo }
        )

        LinearProgressIndicator(
            progress = { progresso / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .semantics { stateDescription = descricaoProgresso },
            color = Lavanda,
            trackColor = VerdeFundo
        )

        Button(
            onClick = aoConcluir,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .heightIn(min = 56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VerdeFundo,
                contentColor = TextoPrimario
            )
        ) {
            Text(stringResource(R.string.concluido))
        }
    }
}
