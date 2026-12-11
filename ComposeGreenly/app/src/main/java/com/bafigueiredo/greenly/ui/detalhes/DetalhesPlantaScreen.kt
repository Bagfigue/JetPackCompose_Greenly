package com.bafigueiredo.greenly.ui.detalhes

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import com.bafigueiredo.greenly.ui.components.mensagemRes
import java.time.LocalDateTime
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.TipoCuidado
import com.bafigueiredo.greenly.notifications.LembretesAndroid
import com.bafigueiredo.greenly.ui.components.BotaoVoltar
import com.bafigueiredo.greenly.ui.components.CardCuidado
import com.bafigueiredo.greenly.ui.components.ChipTexto
import com.bafigueiredo.greenly.ui.components.EstadoCarregando
import com.bafigueiredo.greenly.ui.components.EstadoErro
import com.bafigueiredo.greenly.ui.components.ImagemDaPlanta
import com.bafigueiredo.greenly.ui.components.MensagemCompacta
import com.bafigueiredo.greenly.ui.components.SeletorLocalSheet
import com.bafigueiredo.greenly.ui.components.comoImagemRemota
import com.bafigueiredo.greenly.ui.components.rememberAgora
import com.bafigueiredo.greenly.ui.theme.ErroTexto
import com.bafigueiredo.greenly.ui.theme.Lavanda
import com.bafigueiredo.greenly.ui.theme.RoxoEscuro
import com.bafigueiredo.greenly.ui.theme.TextoPrimario
import com.bafigueiredo.greenly.ui.theme.VerdeValor
import kotlinx.coroutines.launch

/** Versão com estado: liga o ViewModel, a permissão de notificações e as mensagens. */
@Composable
fun DetalhesPlantaScreen(
    viewModel: DetalhesPlantaViewModel,
    aoVoltar: () -> Unit,
    aoAbrirPlanta: (String) -> Unit
) {
    val estado by viewModel.uiState.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val escopo = rememberCoroutineScope()

    // Qual sino foi tocado enquanto o sistema pergunta sobre a permissão (sobrevive a rotação).
    var cuidadoAguardandoPermissao by rememberSaveable { mutableStateOf<String?>(null) }

    val pedirPermissao = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedida ->
        val tipo = cuidadoAguardandoPermissao?.let { TipoCuidado.valueOf(it) }
        cuidadoAguardandoPermissao = null
        if (concedida && tipo != null) {
            viewModel.definirLembrete(tipo, true)
        } else {
            escopo.launch { snackbar.showSnackbar(contexto.getString(R.string.permissao_notificacao_negada)) }
        }
    }

    val aoAlternarLembrete: (TipoCuidado) -> Unit = { tipo ->
        val ativo = (estado as? DetalhesUiState.Conteudo)?.planta?.cuidado(tipo)?.lembreteAtivo == true
        when {
            ativo -> viewModel.definirLembrete(tipo, false)
            LembretesAndroid.temPermissao(contexto) -> viewModel.definirLembrete(tipo, true)
            else -> {
                cuidadoAguardandoPermissao = tipo.name
                pedirPermissao.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DetalhesPlantaContent(
        estado = estado,
        snackbar = snackbar,
        aoVoltar = aoVoltar,
        aoAbrirPlanta = aoAbrirPlanta,
        aoTentarNovamente = viewModel::tentarNovamente,
        aoConcluirCuidado = viewModel::concluirCuidado,
        aoAlternarLembrete = aoAlternarLembrete,
        aoCarregarSimilares = viewModel::carregarSimilares,
        aoTentarSimilaresNovamente = viewModel::tentarSimilaresNovamente,
        aoAdicionarAColecao = viewModel::adicionarAColecao,
        aoCriarLocal = viewModel::criarLocalEAdicionar,
        aoDigitarNovoLocal = viewModel::aoDigitarNovoLocal,
        aoRemoverDaColecao = viewModel::removerDaColecao,
        aoExibirMensagem = viewModel::aoExibirMensagem
    )
}

/** Versão SEM estado (recebe tudo pronto). */
@Composable
fun DetalhesPlantaContent(
    estado: DetalhesUiState,
    snackbar: SnackbarHostState,
    aoVoltar: () -> Unit,
    aoAbrirPlanta: (String) -> Unit,
    aoTentarNovamente: () -> Unit,
    aoConcluirCuidado: (TipoCuidado) -> Unit,
    aoAlternarLembrete: (TipoCuidado) -> Unit,
    aoCarregarSimilares: () -> Unit,
    aoTentarSimilaresNovamente: () -> Unit,
    aoAdicionarAColecao: (String) -> Unit,
    aoCriarLocal: (String) -> Unit,
    aoDigitarNovoLocal: () -> Unit,
    aoRemoverDaColecao: () -> Unit,
    aoExibirMensagem: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current

    if (estado is DetalhesUiState.Conteudo) {
        LaunchedEffect(estado.mensagem) {
            val mensagem = estado.mensagem ?: return@LaunchedEffect
            snackbar.showSnackbar(mensagem.comoTexto(contexto))
            aoExibirMensagem()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        // A foto vai até atrás da barra de status; os recuos são tratados dentro do conteúdo.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (estado) {
                DetalhesUiState.Carregando -> {
                    EstadoCarregando()
                    BotaoVoltarFlutuante(aoVoltar)
                }

                is DetalhesUiState.Erro -> {
                    EstadoErro(erro = estado.erro, aoTentarNovamente = aoTentarNovamente)
                    BotaoVoltarFlutuante(aoVoltar)
                }

                is DetalhesUiState.Conteudo -> ConteudoDaPlanta(
                    estado = estado,
                    aoVoltar = aoVoltar,
                    aoAbrirPlanta = aoAbrirPlanta,
                    aoConcluirCuidado = aoConcluirCuidado,
                    aoAlternarLembrete = aoAlternarLembrete,
                    aoCarregarSimilares = aoCarregarSimilares,
                    aoTentarSimilaresNovamente = aoTentarSimilaresNovamente,
                    aoAdicionarAColecao = aoAdicionarAColecao,
                    aoCriarLocal = aoCriarLocal,
                    aoDigitarNovoLocal = aoDigitarNovoLocal,
                    aoRemoverDaColecao = aoRemoverDaColecao
                )
            }
        }
    }
}

@Composable
private fun BotaoVoltarFlutuante(aoVoltar: () -> Unit) {
    BotaoVoltar(
        aoClicar = aoVoltar,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(16.dp)
    )
}

@Composable
private fun ConteudoDaPlanta(
    estado: DetalhesUiState.Conteudo,
    aoVoltar: () -> Unit,
    aoAbrirPlanta: (String) -> Unit,
    aoConcluirCuidado: (TipoCuidado) -> Unit,
    aoAlternarLembrete: (TipoCuidado) -> Unit,
    aoCarregarSimilares: () -> Unit,
    aoTentarSimilaresNovamente: () -> Unit,
    aoAdicionarAColecao: (String) -> Unit,
    aoCriarLocal: (String) -> Unit,
    aoDigitarNovoLocal: () -> Unit,
    aoRemoverDaColecao: () -> Unit
) {
    val planta = estado.planta

    // Estados só de interface (aba, diálogos) ficam na tela e sobrevivem a rotação com rememberSaveable.
    var abaSelecionada by rememberSaveable { mutableStateOf(0) }
    var mostrandoSeletorDeLocal by rememberSaveable { mutableStateOf(false) }
    var mostrandoConfirmacao by rememberSaveable { mutableStateOf(false) }

    // Só gasta a requisição de "similares" quando o usuário abre a aba "Sobre a planta".
    LaunchedEffect(abaSelecionada) {
        if (abaSelecionada == 1) aoCarregarSimilares()
    }

    val agora = rememberAgora()
    val recuoInferior = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = recuoInferior + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "cabecalho") { Cabecalho(planta, aoVoltar) }

        item(key = "abas") {
            val abas = listOf(R.string.aba_visao_geral, R.string.aba_sobre_planta)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                abas.forEachIndexed { indice, rotulo ->
                    SegmentedButton(
                        selected = abaSelecionada == indice,
                        onClick = { abaSelecionada = indice },
                        shape = SegmentedButtonDefaults.itemShape(index = indice, count = abas.size),
                        label = { Text(stringResource(rotulo)) }
                    )
                }
            }
        }

        if (abaSelecionada == 0) {
            visaoGeral(
                planta = planta,
                agora = { agora.value },
                aoConcluirCuidado = aoConcluirCuidado,
                aoAlternarLembrete = aoAlternarLembrete,
                aoAdicionar = { mostrandoSeletorDeLocal = true },
                aoRemover = { mostrandoConfirmacao = true }
            )
        } else {
            sobreAPlanta(
                estado = estado,
                aoAbrirPlanta = aoAbrirPlanta,
                aoTentarSimilaresNovamente = aoTentarSimilaresNovamente
            )
        }
    }

    if (mostrandoSeletorDeLocal) {
        SeletorLocalSheet(
            locais = estado.locais,
            erroNovoLocal = estado.erroNovoLocal,
            aoEscolher = {
                mostrandoSeletorDeLocal = false
                aoAdicionarAColecao(it)
            },
            aoCriarLocal = { nome ->
                aoCriarLocal(nome)
            },
            aoDigitarNovoLocal = aoDigitarNovoLocal,
            aoDispensar = { mostrandoSeletorDeLocal = false }
        )
        // Quando a planta entra na coleção (inclusive via "novo local"), fecha a folha.
        LaunchedEffect(planta.naColecao) {
            if (planta.naColecao) mostrandoSeletorDeLocal = false
        }
    }

    if (mostrandoConfirmacao) {
        AlertDialog(
            onDismissRequest = { mostrandoConfirmacao = false },
            title = { Text(stringResource(R.string.confirmar_remocao_titulo)) },
            text = { Text(stringResource(R.string.confirmar_remocao_mensagem, planta.nome)) },
            confirmButton = {
                TextButton(onClick = {
                    mostrandoConfirmacao = false
                    aoRemoverDaColecao()
                }) { Text(stringResource(R.string.remover), color = ErroTexto) }
            },
            dismissButton = {
                TextButton(onClick = { mostrandoConfirmacao = false }) {
                    Text(stringResource(R.string.cancelar))
                }
            }
        )
    }
}

// ---------------------------------------------------------------------------------- cabeçalho

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Cabecalho(planta: Planta, aoVoltar: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
    ) {
        ImagemDaPlanta(
            imagem = planta.imagem,
            contentDescription = stringResource(R.string.foto_de, planta.nome),
            modifier = Modifier.fillMaxSize()
        )
        // Degradê para o texto continuar legível sobre qualquer foto.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                    )
                )
        )
        BotaoVoltarFlutuante(aoVoltar)

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Text(
                text = planta.nome,
                style = MaterialTheme.typography.headlineLarge,
                color = TextoPrimario,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = planta.nomeCientifico,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (planta.tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    planta.tags.forEach { ChipTexto(it) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------- aba 1

private fun LazyListScope.visaoGeral(
    planta: Planta,
    agora: () -> LocalDateTime,
    aoConcluirCuidado: (TipoCuidado) -> Unit,
    aoAlternarLembrete: (TipoCuidado) -> Unit,
    aoAdicionar: () -> Unit,
    aoRemover: () -> Unit
) {
    if (planta.naColecao) {
        item(key = "rega") {
            CardCuidado(
                titulo = stringResource(R.string.proxima_rega),
                cuidado = planta.rega,
                agora = agora,
                aoConcluir = { aoConcluirCuidado(TipoCuidado.REGA) },
                aoAlternarLembrete = { aoAlternarLembrete(TipoCuidado.REGA) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        item(key = "adubacao") {
            CardCuidado(
                titulo = stringResource(R.string.proxima_adubacao),
                cuidado = planta.adubacao,
                agora = agora,
                aoConcluir = { aoConcluirCuidado(TipoCuidado.ADUBACAO) },
                aoAlternarLembrete = { aoAlternarLembrete(TipoCuidado.ADUBACAO) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        item(key = "remover") {
            OutlinedButton(
                onClick = aoRemover,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 56.dp),
                border = BorderStroke(1.dp, ErroTexto),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErroTexto)
            ) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.remover_das_minhas_plantas))
            }
        }
    } else {
        item(key = "aviso") {
            Text(
                text = stringResource(R.string.nao_adicionada_info),
                style = MaterialTheme.typography.bodyLarge,
                color = TextoPrimario,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                    .padding(24.dp)
            )
        }
        item(key = "adicionar") {
            Button(
                onClick = aoAdicionar,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Lavanda, contentColor = RoxoEscuro)
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.adicionar_as_minhas_plantas))
            }
        }
    }
}

// ---------------------------------------------------------------------------------- aba 2

private fun LazyListScope.sobreAPlanta(
    estado: DetalhesUiState.Conteudo,
    aoAbrirPlanta: (String) -> Unit,
    aoTentarSimilaresNovamente: () -> Unit
) {
    val planta = estado.planta

    item(key = "descricao") {
        CartaoDeSecao(titulo = stringResource(R.string.titulo_descricao)) {
            Text(
                text = planta.descricao ?: stringResource(R.string.sem_descricao),
                style = MaterialTheme.typography.bodyLarge,
                color = TextoPrimario,
                modifier = Modifier.padding(top = 8.dp)
            )
            // Transparência: a API entrega a descrição em inglês.
            if (planta.perenualId != null && planta.descricao != null) {
                Text(
                    text = stringResource(R.string.descricao_idioma_original),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }

    item(key = "detalhes") {
        val d = planta.detalhes
        // Valor null = a linha não aparece.
        val linhas: List<Pair<Int, String?>> = listOf(
            R.string.detalhe_nome_cientifico to planta.nomeCientifico,
            R.string.detalhe_familia to d.familia,
            R.string.detalhe_origem to d.origem,
            R.string.detalhe_tipo to d.tipo,
            R.string.detalhe_porte to d.porte,
            R.string.detalhe_luminosidade to d.luminosidade,
            R.string.detalhe_rega to d.rega,
            R.string.detalhe_dificuldade to d.dificuldade,
            R.string.detalhe_toxicidade to d.toxicidade
        )
        CartaoDeSecao(titulo = stringResource(R.string.titulo_detalhes)) {
            linhas.forEach { (rotulo, valor) ->
                if (valor != null) LinhaDeDetalhe(stringResource(rotulo), valor)
            }
        }
    }

    item(key = "similares") {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.titulo_similares),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .semantics { heading() }
            )
            Spacer(Modifier.height(16.dp))

            when (val similares = estado.similares) {
                SimilaresUiState.Inicial, SimilaresUiState.Carregando ->
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }

                SimilaresUiState.Vazio -> MensagemCompacta(R.string.similares_vazio)

                is SimilaresUiState.Erro -> MensagemCompacta(
                    mensagem = similares.erro.mensagemRes(),
                    aoTentarNovamente = aoTentarSimilaresNovamente
                )

                is SimilaresUiState.Conteudo -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = similares.itens, key = { it.resumo.perenualId }) { item ->
                        ItemSimilar(item = item, aoClicar = { aoAbrirPlanta(item.resumo.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CartaoDeSecao(titulo: String, conteudo: @Composable () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .padding(24.dp)
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() }
        )
        conteudo()
    }
}

@Composable
private fun LinhaDeDetalhe(rotulo: String, valor: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelLarge,
            color = TextoPrimario,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = VerdeValor,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ItemSimilar(item: ItemSimilarUi, aoClicar: () -> Unit) {
    Column(
        modifier = Modifier
            .width(112.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = aoClicar)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ImagemDaPlanta(
            imagem = item.resumo.imagemUrl.comoImagemRemota(),
            contentDescription = null,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .border(1.dp, TextoPrimario, CircleShape)
        )
        Text(
            text = item.resumo.nome,
            style = MaterialTheme.typography.bodyMedium,
            color = TextoPrimario,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (item.naColecao) {
            Text(
                text = stringResource(R.string.similar_na_colecao),
                style = MaterialTheme.typography.labelMedium,
                color = Lavanda,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ---------------------------------------------------------------------------------- auxiliares

private fun MensagemDetalhes.comoTexto(contexto: Context): String = when (this) {
    is MensagemDetalhes.CuidadoConcluido -> contexto.getString(
        if (tipo == TipoCuidado.REGA) R.string.cuidado_concluido else R.string.adubacao_concluida
    )
    is MensagemDetalhes.LembreteAtivado -> contexto.getString(R.string.lembrete_ativado)
    is MensagemDetalhes.LembreteDesativado -> contexto.getString(R.string.lembrete_desativado)
    is MensagemDetalhes.PlantaAdicionada -> contexto.getString(R.string.planta_adicionada, nome, local)
    is MensagemDetalhes.PlantaRemovida -> contexto.getString(R.string.planta_removida, nome)
}
