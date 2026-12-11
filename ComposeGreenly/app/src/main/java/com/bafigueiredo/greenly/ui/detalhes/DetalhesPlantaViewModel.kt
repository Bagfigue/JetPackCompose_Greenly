package com.bafigueiredo.greenly.ui.detalhes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bafigueiredo.greenly.data.PlantasRepository
import com.bafigueiredo.greenly.domain.ErroNomeLocal
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.domain.TipoCuidado
import com.bafigueiredo.greenly.domain.comoErroPlantas
import com.bafigueiredo.greenly.domain.normalizarNomeLocal
import com.bafigueiredo.greenly.domain.validarNomeLocal
import com.bafigueiredo.greenly.notifications.LembreteScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemSimilarUi(val resumo: PlantaResumo, val naColecao: Boolean)

sealed interface SimilaresUiState {
    data object Inicial : SimilaresUiState
    data object Carregando : SimilaresUiState
    data object Vazio : SimilaresUiState
    data class Conteudo(val itens: List<ItemSimilarUi>) : SimilaresUiState
    data class Erro(val erro: ErroPlantas) : SimilaresUiState
}

sealed interface MensagemDetalhes {
    data class CuidadoConcluido(val tipo: TipoCuidado) : MensagemDetalhes
    data class LembreteAtivado(val tipo: TipoCuidado) : MensagemDetalhes
    data class LembreteDesativado(val tipo: TipoCuidado) : MensagemDetalhes
    data class PlantaAdicionada(val nome: String, val local: String) : MensagemDetalhes
    data class PlantaRemovida(val nome: String) : MensagemDetalhes
}

sealed interface DetalhesUiState {
    data object Carregando : DetalhesUiState
    data class Erro(val erro: ErroPlantas) : DetalhesUiState
    data class Conteudo(
        val planta: Planta,
        val similares: SimilaresUiState,
        val locais: List<String>,
        val erroNovoLocal: ErroNomeLocal?,
        val mensagem: MensagemDetalhes?
    ) : DetalhesUiState
}

private sealed interface RemotoEstado {
    data object Carregando : RemotoEstado
    data class Conteudo(val planta: Planta) : RemotoEstado
    data class Erro(val erro: ErroPlantas) : RemotoEstado
}

private data class Extras(
    val similares: SimilaresUiState = SimilaresUiState.Inicial,
    val erroNovoLocal: ErroNomeLocal? = null,
    val mensagem: MensagemDetalhes? = null
)

/**
 * Estado da tela de detalhes de UMA planta ([plantaId]).
 *
 * Duas origens possíveis para a planta exibida:
 *  1. Está na coleção -> vem do Flow do disco (reativo: concluir rega, lembrete, etc. aparecem sozinhos).
 *  2. Não está -> busca os detalhes na API (com cache) e mostra com o botão "Adicionar".
 * Ao adicionar, a planta passa a vir da coleção (origem 1) sem a tela precisar "trocar" nada.
 */
class DetalhesPlantaViewModel(
    private val plantaId: String,
    private val repositorio: PlantasRepository,
    private val lembretes: LembreteScheduler
) : ViewModel() {

    private val remoto = MutableStateFlow<RemotoEstado>(RemotoEstado.Carregando)
    private val extras = MutableStateFlow(Extras())
    private var cargaRemota: Job? = null
    private var cargaSimilares: Job? = null

    val uiState: StateFlow<DetalhesUiState> = combine(
        repositorio.observarPlanta(plantaId),
        remoto,
        extras,
        repositorio.observarLocais()
    ) { naColecao, doCatalogo, ex, locais ->
        val planta = naColecao ?: (doCatalogo as? RemotoEstado.Conteudo)?.planta
        when {
            planta != null -> DetalhesUiState.Conteudo(planta, ex.similares, locais, ex.erroNovoLocal, ex.mensagem)
            doCatalogo is RemotoEstado.Erro -> DetalhesUiState.Erro(doCatalogo.erro)
            else -> DetalhesUiState.Carregando
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DetalhesUiState.Carregando
    )

    init {
        carregarDoCatalogoSeNecessario()
    }

    // ---------------------------------------------------------------- carga remota

    fun tentarNovamente() {
        carregarDoCatalogoSeNecessario()
    }

    private fun carregarDoCatalogoSeNecessario() {
        cargaRemota?.cancel()
        cargaRemota = viewModelScope.launch {
            if (repositorio.observarPlanta(plantaId).first() != null) return@launch

            val perenualId = Planta.perenualIdDe(plantaId)
            if (perenualId == null) {
                remoto.value = RemotoEstado.Erro(ErroPlantas.NaoEncontrado())
                return@launch
            }

            remoto.value = RemotoEstado.Carregando
            remoto.value = repositorio.detalhesDoCatalogo(perenualId).fold(
                onSuccess = { RemotoEstado.Conteudo(it) },
                onFailure = { RemotoEstado.Erro(it.comoErroPlantas()) }
            )
        }
    }

    // ---------------------------------------------------------------- plantas similares

    /** Chamada quando o usuário abre a aba "Sobre a planta" (só então gasta uma requisição da API). */
    fun carregarSimilares() {
        val estadoAtual = extras.value.similares
        if (estadoAtual is SimilaresUiState.Carregando || estadoAtual is SimilaresUiState.Conteudo) return
        val planta = plantaAtual() ?: return

        cargaSimilares?.cancel()
        extras.update { it.copy(similares = SimilaresUiState.Carregando) }

        cargaSimilares = viewModelScope.launch {
            val idsNaColecao = repositorio.observarColecao().first().map { it.id }.toSet()
            val novoEstado = repositorio.similaresDe(planta).fold(
                onSuccess = { lista ->
                    if (lista.isEmpty()) SimilaresUiState.Vazio
                    else SimilaresUiState.Conteudo(lista.map { ItemSimilarUi(it, it.id in idsNaColecao) })
                },
                onFailure = { SimilaresUiState.Erro(it.comoErroPlantas()) }
            )
            extras.update { it.copy(similares = novoEstado) }
        }
    }

    fun tentarSimilaresNovamente() {
        extras.update { it.copy(similares = SimilaresUiState.Inicial) }
        carregarSimilares()
    }

    // ---------------------------------------------------------------- cuidados e lembretes

    fun concluirCuidado(tipo: TipoCuidado) {
        viewModelScope.launch {
            val nova = repositorio.concluirCuidado(plantaId, tipo) ?: return@launch
            // Se havia lembrete, reprograma para o novo vencimento (e apaga a notificação antiga).
            if (nova.cuidado(tipo).lembreteAtivo) lembretes.agendar(nova, tipo)
            mostrar(MensagemDetalhes.CuidadoConcluido(tipo))
        }
    }

    fun definirLembrete(tipo: TipoCuidado, ativo: Boolean) {
        viewModelScope.launch {
            val nova = repositorio.definirLembrete(plantaId, tipo, ativo) ?: return@launch
            if (ativo) lembretes.agendar(nova, tipo) else lembretes.cancelar(plantaId, tipo)
            mostrar(if (ativo) MensagemDetalhes.LembreteAtivado(tipo) else MensagemDetalhes.LembreteDesativado(tipo))
        }
    }

    // ---------------------------------------------------------------- coleção

    fun adicionarAColecao(local: String) {
        val planta = plantaAtual() ?: return
        viewModelScope.launch {
            repositorio.adicionar(planta, local)
            extras.update { it.copy(erroNovoLocal = null) }
            mostrar(MensagemDetalhes.PlantaAdicionada(planta.nome, local))
        }
    }

    fun criarLocalEAdicionar(nome: String) {
        viewModelScope.launch {
            val existentes = repositorio.observarLocais().first()
            val erro = validarNomeLocal(nome, existentes)
            if (erro != null) {
                extras.update { it.copy(erroNovoLocal = erro) }
                return@launch
            }
            val normalizado = normalizarNomeLocal(nome)
            repositorio.adicionarLocal(normalizado)
            adicionarAColecao(normalizado)
        }
    }

    fun aoDigitarNovoLocal() {
        extras.update { it.copy(erroNovoLocal = null) }
    }

    fun removerDaColecao() {
        val planta = plantaAtual() ?: return
        viewModelScope.launch {
            // Sem planta, sem lembretes.
            lembretes.cancelar(plantaId, TipoCuidado.REGA)
            lembretes.cancelar(plantaId, TipoCuidado.ADUBACAO)

            // Guarda a versão "de catálogo" para a tela continuar mostrando a espécie após a remoção.
            remoto.value = RemotoEstado.Conteudo(planta.removerDaColecao())
            repositorio.remover(plantaId)
            mostrar(MensagemDetalhes.PlantaRemovida(planta.nome))
        }
    }

    fun aoExibirMensagem() {
        extras.update { it.copy(mensagem = null) }
    }

    // ---------------------------------------------------------------- auxiliares

    private fun plantaAtual(): Planta? = (uiState.value as? DetalhesUiState.Conteudo)?.planta

    private fun mostrar(mensagem: MensagemDetalhes) {
        extras.update { it.copy(mensagem = mensagem) }
    }
}
