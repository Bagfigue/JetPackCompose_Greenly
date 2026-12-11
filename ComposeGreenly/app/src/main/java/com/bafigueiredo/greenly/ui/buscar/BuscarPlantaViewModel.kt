package com.bafigueiredo.greenly.ui.buscar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bafigueiredo.greenly.data.PlantasRepository
import com.bafigueiredo.greenly.domain.ErroConsulta
import com.bafigueiredo.greenly.domain.ErroNomeLocal
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.domain.comoErroPlantas
import com.bafigueiredo.greenly.domain.normalizarNomeLocal
import com.bafigueiredo.greenly.domain.validarConsulta
import com.bafigueiredo.greenly.domain.validarNomeLocal
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemBuscaUi(val resumo: PlantaResumo, val naColecao: Boolean)

/** Os estados visuais da busca: inicial, carregando, conteúdo, vazio e erro. */
sealed interface ResultadoBuscaUi {
    data object Inicial : ResultadoBuscaUi
    data object Carregando : ResultadoBuscaUi
    data class Conteudo(val itens: List<ItemBuscaUi>) : ResultadoBuscaUi
    data class Vazio(val consulta: String) : ResultadoBuscaUi
    data class Erro(val erro: ErroPlantas) : ResultadoBuscaUi
}

/** Mensagens passageiras (snackbar). A UI converte em texto; o ViewModel não conhece Context. */
sealed interface MensagemBusca {
    data class PlantaAdicionada(val nome: String, val local: String) : MensagemBusca
}

data class BuscarUiState(
    val consulta: String = "",
    val erroConsulta: ErroConsulta? = null,
    val resultado: ResultadoBuscaUi = ResultadoBuscaUi.Inicial,
    /** Resultado cujo "+" foi tocado: enquanto não for null, a folha de escolher local está aberta. */
    val plantaParaAdicionar: PlantaResumo? = null,
    val locais: List<String> = emptyList(),
    val erroNovoLocal: ErroNomeLocal? = null,
    val mensagem: MensagemBusca? = null
)

private sealed interface BuscaBruta {
    data object Inicial : BuscaBruta
    data object Carregando : BuscaBruta
    data class Conteudo(val lista: List<PlantaResumo>) : BuscaBruta
    data class Vazio(val consulta: String) : BuscaBruta
    data class Erro(val erro: ErroPlantas) : BuscaBruta
}

private data class EstadoInterno(
    val consulta: String = "",
    val erroConsulta: ErroConsulta? = null,
    val busca: BuscaBruta = BuscaBruta.Inicial,
    val plantaParaAdicionar: PlantaResumo? = null,
    val erroNovoLocal: ErroNomeLocal? = null,
    val mensagem: MensagemBusca? = null
)

/**
 * Tela "Encontrar uma planta": formulário de busca com validação + resultados da API.
 *
 * - A busca só dispara ao confirmar (botão ou tecla "buscar"), não a cada letra: o plano
 *   gratuito do Perenual tem limite diário de requisições.
 * - Uma nova busca CANCELA a anterior (Job), então nunca chega resultado velho por cima do novo.
 * - O que aparece como "já adicionada" vem do Flow da coleção, ou seja, é sempre atual.
 */
class BuscarPlantaViewModel(
    private val repositorio: PlantasRepository
) : ViewModel() {

    private val interno = MutableStateFlow(EstadoInterno())
    private var buscaEmAndamento: Job? = null

    val uiState: StateFlow<BuscarUiState> = combine(
        interno,
        repositorio.observarColecao(),
        repositorio.observarLocais()
    ) { estado, colecao, locais ->
        val idsNaColecao = colecao.map { it.id }.toSet()

        BuscarUiState(
            consulta = estado.consulta,
            erroConsulta = estado.erroConsulta,
            resultado = when (val busca = estado.busca) {
                BuscaBruta.Inicial -> ResultadoBuscaUi.Inicial
                BuscaBruta.Carregando -> ResultadoBuscaUi.Carregando
                is BuscaBruta.Vazio -> ResultadoBuscaUi.Vazio(busca.consulta)
                is BuscaBruta.Erro -> ResultadoBuscaUi.Erro(busca.erro)
                is BuscaBruta.Conteudo -> ResultadoBuscaUi.Conteudo(
                    busca.lista.map { ItemBuscaUi(it, it.id in idsNaColecao) }
                )
            },
            plantaParaAdicionar = estado.plantaParaAdicionar,
            locais = locais,
            erroNovoLocal = estado.erroNovoLocal,
            mensagem = estado.mensagem
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BuscarUiState()
    )

    fun aoMudarConsulta(texto: String) {
        interno.update { it.copy(consulta = texto, erroConsulta = null) }
    }

    fun buscar() {
        val consulta = interno.value.consulta
        val erro = validarConsulta(consulta)
        if (erro != null) {
            interno.update { it.copy(erroConsulta = erro) }
            return
        }

        val termo = consulta.trim()
        buscaEmAndamento?.cancel()
        interno.update { it.copy(busca = BuscaBruta.Carregando, erroConsulta = null) }

        buscaEmAndamento = viewModelScope.launch {
            val resultado = repositorio.buscarNoCatalogo(termo)
            val busca = resultado.fold(
                onSuccess = { lista ->
                    if (lista.isEmpty()) BuscaBruta.Vazio(termo) else BuscaBruta.Conteudo(lista)
                },
                onFailure = { BuscaBruta.Erro(it.comoErroPlantas()) }
            )
            interno.update { it.copy(busca = busca) }
        }
    }

    // ---------------------------------------------------------------- adicionar à coleção

    fun aoToqueAdicionar(resumo: PlantaResumo) {
        interno.update { it.copy(plantaParaAdicionar = resumo, erroNovoLocal = null) }
    }

    fun aoDispensarEscolhaDeLocal() {
        interno.update { it.copy(plantaParaAdicionar = null, erroNovoLocal = null) }
    }

    fun aoEscolherLocal(local: String) {
        val resumo = interno.value.plantaParaAdicionar ?: return
        interno.update { it.copy(plantaParaAdicionar = null, erroNovoLocal = null) }

        viewModelScope.launch {
            val planta = repositorio.adicionarDoResumo(resumo, local)
            interno.update { it.copy(mensagem = MensagemBusca.PlantaAdicionada(planta.nome, local)) }
        }
    }

    /** Formulário "novo local": valida e, se estiver ok, cria o local e já adiciona a planta nele. */
    fun aoCriarLocal(nome: String) {
        viewModelScope.launch {
            val existentes = repositorio.observarLocais().first()
            val erro = validarNomeLocal(nome, existentes)
            if (erro != null) {
                interno.update { it.copy(erroNovoLocal = erro) }
                return@launch
            }

            val normalizado = normalizarNomeLocal(nome)
            repositorio.adicionarLocal(normalizado)
            aoEscolherLocal(normalizado)
        }
    }

    fun aoDigitarNovoLocal() {
        interno.update { it.copy(erroNovoLocal = null) }
    }

    fun aoExibirMensagem() {
        interno.update { it.copy(mensagem = null) }
    }
}
