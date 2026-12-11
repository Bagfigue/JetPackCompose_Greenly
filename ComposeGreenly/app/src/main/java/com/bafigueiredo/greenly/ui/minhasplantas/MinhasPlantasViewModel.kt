package com.bafigueiredo.greenly.ui.minhasplantas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bafigueiredo.greenly.data.PlantasRepository
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.StatusPlanta
import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class AbaColecao { MINHAS_PLANTAS, LOCAIS }

data class ContagemStatus(val saudaveis: Int, val atencao: Int, val criticas: Int)

data class ItemPlantaUi(val planta: Planta, val status: StatusPlanta)

data class GrupoLocalUi(val local: String, val itens: List<ItemPlantaUi>)

/** Os quatro estados visuais da lista: carregando, vazia, com conteúdo ou erro. */
sealed interface ColecaoUiState {
    data object Carregando : ColecaoUiState
    data object Vazia : ColecaoUiState
    data object Erro : ColecaoUiState
    data class Conteudo(
        val itens: List<ItemPlantaUi>,
        val grupos: List<GrupoLocalUi>,
        val contagem: ContagemStatus
    ) : ColecaoUiState
}

data class MinhasPlantasUiState(
    val aba: AbaColecao = AbaColecao.MINHAS_PLANTAS,
    val colecao: ColecaoUiState = ColecaoUiState.Carregando
)

/**
 * Estado da tela "Minhas plantas". A coleção vem do disco como Flow, então a lista se atualiza
 * sozinha quando algo muda em outra tela. Um "relógio" a cada minuto reavalia os status
 * (uma rega pode vencer sem nenhuma gravação acontecer).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MinhasPlantasViewModel(
    repositorio: PlantasRepository,
    private val relogio: () -> LocalDateTime = { LocalDateTime.now() },
    intervaloRelogioMs: Long = 60_000L
) : ViewModel() {

    private val aba = MutableStateFlow(AbaColecao.MINHAS_PLANTAS)
    private val tentativa = MutableStateFlow(0)

    private val colecao: Flow<ColecaoUiState> = tentativa.flatMapLatest {
        combine(repositorio.observarColecao(), batidasDoRelogio(intervaloRelogioMs)) { plantas, _ ->
            montarEstado(plantas)
        }.catch { emit(ColecaoUiState.Erro) }
    }

    val uiState: StateFlow<MinhasPlantasUiState> =
        combine(aba, colecao) { abaAtual, colecaoAtual ->
            MinhasPlantasUiState(abaAtual, colecaoAtual)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MinhasPlantasUiState()
        )

    fun selecionarAba(nova: AbaColecao) {
        aba.value = nova
    }

    fun tentarNovamente() {
        tentativa.update { it + 1 }
    }

    private fun batidasDoRelogio(intervaloMs: Long): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(intervaloMs)
        }
    }

    private fun montarEstado(plantas: List<Planta>): ColecaoUiState {
        if (plantas.isEmpty()) return ColecaoUiState.Vazia

        val agora = relogio()
        val itens = plantas.map { ItemPlantaUi(it, it.status(agora)) }

        val grupos = itens
            .groupBy { it.planta.local.orEmpty() }
            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
            .map { (local, doLocal) -> GrupoLocalUi(local, doLocal) }

        val contagem = ContagemStatus(
            saudaveis = itens.count { it.status == StatusPlanta.SAUDAVEL },
            atencao = itens.count { it.status == StatusPlanta.ATENCAO },
            criticas = itens.count { it.status == StatusPlanta.CRITICO }
        )

        return ColecaoUiState.Conteudo(itens, grupos, contagem)
    }
}
