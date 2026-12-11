package com.bafigueiredo.greenly.ui.minhasplantas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.StatusPlanta
import com.bafigueiredo.greenly.ui.components.ContadorStatus
import com.bafigueiredo.greenly.ui.components.EstadoCarregando
import com.bafigueiredo.greenly.ui.components.EstadoMensagem
import com.bafigueiredo.greenly.ui.components.ItemPlantaCard
import com.bafigueiredo.greenly.ui.components.rotuloRes
import com.bafigueiredo.greenly.ui.theme.Lavanda
import com.bafigueiredo.greenly.ui.theme.RoxoEscuro
import com.bafigueiredo.greenly.ui.theme.VerdeTrilho

/** Versão com estado: liga o ViewModel à tela. */
@Composable
fun MinhasPlantasScreen(
    viewModel: MinhasPlantasViewModel,
    aoAbrirPlanta: (String) -> Unit,
    aoAdicionar: () -> Unit
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()

    MinhasPlantasContent(
        estado = estado,
        aoSelecionarAba = viewModel::selecionarAba,
        aoTentarNovamente = viewModel::tentarNovamente,
        aoAbrirPlanta = aoAbrirPlanta,
        aoAdicionar = aoAdicionar
    )
}

/** Versão SEM estado: só desenha o que recebe (fácil de testar e de pré-visualizar). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinhasPlantasContent(
    estado: MinhasPlantasUiState,
    aoSelecionarAba: (AbaColecao) -> Unit,
    aoTentarNovamente: () -> Unit,
    aoAbrirPlanta: (String) -> Unit,
    aoAdicionar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.titulo_minhas_plantas),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                FilledIconButton(
                    onClick = aoAdicionar,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Lavanda,
                        contentColor = RoxoEscuro
                    )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.adicionar_planta)
                    )
                }
            }

            val abas = listOf(
                AbaColecao.MINHAS_PLANTAS to R.string.aba_minhas_plantas,
                AbaColecao.LOCAIS to R.string.aba_locais
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                abas.forEachIndexed { indice, (aba, rotulo) ->
                    SegmentedButton(
                        selected = estado.aba == aba,
                        onClick = { aoSelecionarAba(aba) },
                        shape = SegmentedButtonDefaults.itemShape(index = indice, count = abas.size),
                        label = { Text(stringResource(rotulo)) }
                    )
                }
            }

            when (val colecao = estado.colecao) {
                ColecaoUiState.Carregando -> EstadoCarregando()

                ColecaoUiState.Vazia -> EstadoMensagem(
                    titulo = stringResource(R.string.colecao_vazia_titulo),
                    mensagem = stringResource(R.string.colecao_vazia_mensagem),
                    textoAcao = stringResource(R.string.adicionar_planta),
                    aoClicarNaAcao = aoAdicionar
                )

                ColecaoUiState.Erro -> EstadoMensagem(
                    titulo = stringResource(R.string.colecao_erro_titulo),
                    mensagem = stringResource(R.string.colecao_erro_mensagem),
                    textoAcao = stringResource(R.string.tentar_novamente),
                    aoClicarNaAcao = aoTentarNovamente
                )

                is ColecaoUiState.Conteudo -> ListaDePlantas(
                    colecao = colecao,
                    aba = estado.aba,
                    aoAbrirPlanta = aoAbrirPlanta
                )
            }
        }
    }
}

@Composable
private fun ListaDePlantas(
    colecao: ColecaoUiState.Conteudo,
    aba: AbaColecao,
    aoAbrirPlanta: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (aba) {
            AbaColecao.MINHAS_PLANTAS -> {
                item(key = "resumo") { ResumoPorStatus(colecao.contagem) }
                items(items = colecao.itens, key = { it.planta.id }) { item ->
                    ItemPlantaCard(
                        planta = item.planta,
                        status = item.status,
                        aoClicar = { aoAbrirPlanta(item.planta.id) }
                    )
                }
            }

            AbaColecao.LOCAIS -> colecao.grupos.forEach { grupo ->
                item(key = "local-${grupo.local}") {
                    Text(
                        text = grupo.local,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .semantics { heading() }
                    )
                }
                items(items = grupo.itens, key = { "${grupo.local}/${it.planta.id}" }) { item ->
                    ItemPlantaCard(
                        planta = item.planta,
                        status = item.status,
                        aoClicar = { aoAbrirPlanta(item.planta.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumoPorStatus(contagem: ContagemStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VerdeTrilho, RoundedCornerShape(24.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ContadorStatus(contagem.saudaveis, stringResource(StatusPlanta.SAUDAVEL.rotuloRes()), Modifier.weight(1f))
        ContadorStatus(contagem.atencao, stringResource(StatusPlanta.ATENCAO.rotuloRes()), Modifier.weight(1f))
        ContadorStatus(contagem.criticas, stringResource(StatusPlanta.CRITICO.rotuloRes()), Modifier.weight(1f))
    }
}
