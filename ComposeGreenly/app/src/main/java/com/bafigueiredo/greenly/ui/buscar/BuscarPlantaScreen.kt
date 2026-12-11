package com.bafigueiredo.greenly.ui.buscar

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.ui.components.BotaoVoltar
import com.bafigueiredo.greenly.ui.components.EstadoCarregando
import com.bafigueiredo.greenly.ui.components.EstadoErro
import com.bafigueiredo.greenly.ui.components.EstadoMensagem
import com.bafigueiredo.greenly.ui.components.ImagemDaPlanta
import com.bafigueiredo.greenly.ui.components.SeletorLocalSheet
import com.bafigueiredo.greenly.ui.components.comoImagemRemota
import com.bafigueiredo.greenly.ui.components.mensagemRes
import com.bafigueiredo.greenly.ui.theme.Lavanda

@Composable
fun BuscarPlantaScreen(
    viewModel: BuscarPlantaViewModel,
    aoVoltar: () -> Unit,
    aoAbrirPlanta: (String) -> Unit
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    BuscarPlantaContent(
        estado = estado,
        aoMudarConsulta = viewModel::aoMudarConsulta,
        aoBuscar = viewModel::buscar,
        aoToqueAdicionar = viewModel::aoToqueAdicionar,
        aoEscolherLocal = viewModel::aoEscolherLocal,
        aoCriarLocal = viewModel::aoCriarLocal,
        aoDigitarNovoLocal = viewModel::aoDigitarNovoLocal,
        aoDispensarEscolhaDeLocal = viewModel::aoDispensarEscolhaDeLocal,
        aoExibirMensagem = viewModel::aoExibirMensagem,
        aoVoltar = aoVoltar,
        aoAbrirPlanta = aoAbrirPlanta
    )
}

@Composable
fun BuscarPlantaContent(
    estado: BuscarUiState,
    aoMudarConsulta: (String) -> Unit,
    aoBuscar: () -> Unit,
    aoToqueAdicionar: (PlantaResumo) -> Unit,
    aoEscolherLocal: (String) -> Unit,
    aoCriarLocal: (String) -> Unit,
    aoDigitarNovoLocal: () -> Unit,
    aoDispensarEscolhaDeLocal: () -> Unit,
    aoExibirMensagem: () -> Unit,
    aoVoltar: () -> Unit,
    aoAbrirPlanta: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val teclado = LocalSoftwareKeyboardController.current

    // Mensagem passageira: exibe e avisa o ViewModel para "consumi-la" (sobrevive a rotação).
    LaunchedEffect(estado.mensagem) {
        val mensagem = estado.mensagem ?: return@LaunchedEffect
        snackbar.showSnackbar(mensagem.comoTexto(contexto))
        aoExibirMensagem()
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
        ) {
            BotaoVoltar(
                aoClicar = aoVoltar,
                modifier = Modifier.padding(start = 16.dp, top = 8.dp)
            )

            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    text = stringResource(R.string.buscar_titulo),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.buscar_subtitulo),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                // ---- formulário de busca (com validação)
                OutlinedTextField(
                    value = estado.consulta,
                    onValueChange = aoMudarConsulta,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.buscar_rotulo)) },
                    placeholder = { Text(stringResource(R.string.buscar_placeholder)) },
                    leadingIcon = {
                        Icon(painterResource(R.drawable.ic_search), contentDescription = null)
                    },
                    singleLine = true,
                    isError = estado.erroConsulta != null,
                    supportingText = {
                        Text(stringResource(estado.erroConsulta?.mensagemRes() ?: R.string.buscar_dica))
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        teclado?.hide()
                        aoBuscar()
                    })
                )
                Button(
                    onClick = {
                        teclado?.hide()
                        aoBuscar()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .heightIn(min = 56.dp)
                ) {
                    Text(stringResource(R.string.buscar_botao))
                }
            }

            // ---- resultados
            when (val resultado = estado.resultado) {
                ResultadoBuscaUi.Inicial -> EstadoMensagem(
                    titulo = stringResource(R.string.buscar_inicial_titulo),
                    mensagem = stringResource(R.string.buscar_inicial_mensagem)
                )

                ResultadoBuscaUi.Carregando -> EstadoCarregando()

                is ResultadoBuscaUi.Vazio -> EstadoMensagem(
                    titulo = stringResource(R.string.buscar_vazio_titulo),
                    mensagem = stringResource(R.string.buscar_vazio_mensagem, resultado.consulta)
                )

                is ResultadoBuscaUi.Erro -> EstadoErro(
                    erro = resultado.erro,
                    aoTentarNovamente = aoBuscar
                )

                is ResultadoBuscaUi.Conteudo -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = resultado.itens, key = { it.resumo.perenualId }) { item ->
                        ItemDeBusca(
                            item = item,
                            aoAbrir = { aoAbrirPlanta(item.resumo.id) },
                            aoAdicionar = { aoToqueAdicionar(item.resumo) }
                        )
                    }
                }
            }
        }
    }

    // ---- folha "Escolha o local da planta"
    if (estado.plantaParaAdicionar != null) {
        SeletorLocalSheet(
            locais = estado.locais,
            erroNovoLocal = estado.erroNovoLocal,
            aoEscolher = aoEscolherLocal,
            aoCriarLocal = aoCriarLocal,
            aoDigitarNovoLocal = aoDigitarNovoLocal,
            aoDispensar = aoDispensarEscolhaDeLocal
        )
    }
}

@Composable
private fun ItemDeBusca(
    item: ItemBuscaUi,
    aoAbrir: () -> Unit,
    aoAdicionar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = aoAbrir)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ImagemDaPlanta(
            imagem = item.resumo.imagemUrl.comoImagemRemota(),
            contentDescription = null,
            modifier = Modifier
                .size(width = 64.dp, height = 96.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = item.resumo.nome,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.resumo.nomeCientifico,
                style = MaterialTheme.typography.labelMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))

        if (item.naColecao) {
            val descricao = stringResource(R.string.ja_na_colecao, item.resumo.nome)
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = descricao,
                tint = Lavanda,
                modifier = Modifier.size(48.dp).padding(12.dp)
            )
        } else {
            val descricao = stringResource(R.string.adicionar_item, item.resumo.nome)
            FilledTonalIconButton(onClick = aoAdicionar) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = descricao)
            }
        }
    }
}

private fun MensagemBusca.comoTexto(contexto: Context): String = when (this) {
    is MensagemBusca.PlantaAdicionada -> contexto.getString(R.string.planta_adicionada, nome, local)
}
