package com.bafigueiredo.greenly.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.ErroPlantas

/** Estado "carregando": indicador centralizado, com descrição para leitores de tela. */
@Composable
fun EstadoCarregando(modifier: Modifier = Modifier) {
    val descricao = stringResource(R.string.carregando)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = descricao },
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/**
 * Estado "informativo" genérico: vazio, inicial ou erro. É uma região "live": leitores de tela
 * anunciam a mensagem assim que ela aparece.
 */
@Composable
fun EstadoMensagem(
    titulo: String,
    mensagem: String,
    modifier: Modifier = Modifier,
    textoAcao: String? = null,
    aoClicarNaAcao: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PlaceholderPlanta(Modifier.size(80.dp).clip(CircleShape))
        Spacer(Modifier.height(16.dp))
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = mensagem,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (textoAcao != null && aoClicarNaAcao != null) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = aoClicarNaAcao,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(textoAcao)
            }
        }
    }
}

/** Erro da API com texto específico para cada tipo e botão de "tentar novamente" quando faz sentido. */
@Composable
fun EstadoErro(
    erro: ErroPlantas,
    modifier: Modifier = Modifier,
    aoTentarNovamente: (() -> Unit)? = null
) {
    EstadoMensagem(
        titulo = stringResource(erro.tituloRes()),
        mensagem = stringResource(erro.mensagemRes()),
        modifier = modifier,
        textoAcao = if (aoTentarNovamente != null && erro.podeTentarNovamente()) {
            stringResource(R.string.tentar_novamente)
        } else null,
        aoClicarNaAcao = if (erro.podeTentarNovamente()) aoTentarNovamente else null
    )
}

/** Versão compacta (sem ocupar a tela toda), para erros dentro de uma seção. */
@Composable
fun MensagemCompacta(
    @StringRes mensagem: Int,
    modifier: Modifier = Modifier,
    aoTentarNovamente: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(mensagem),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (aoTentarNovamente != null) {
            Button(
                onClick = aoTentarNovamente,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.tentar_novamente))
            }
        }
    }
}
