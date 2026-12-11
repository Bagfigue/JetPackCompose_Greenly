package com.bafigueiredo.greenly.ui

import com.bafigueiredo.greenly.FakeLembretes
import com.bafigueiredo.greenly.FakeLocal
import com.bafigueiredo.greenly.FakeRemoto
import com.bafigueiredo.greenly.data.PlantasRepositoryImpl
import com.bafigueiredo.greenly.domain.ErroConsulta
import com.bafigueiredo.greenly.domain.ErroNomeLocal
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.domain.PlantasSemente
import com.bafigueiredo.greenly.domain.TipoCuidado
import com.bafigueiredo.greenly.plantaDoCatalogo
import com.bafigueiredo.greenly.ui.buscar.BuscarPlantaViewModel
import com.bafigueiredo.greenly.ui.buscar.MensagemBusca
import com.bafigueiredo.greenly.ui.buscar.ResultadoBuscaUi
import com.bafigueiredo.greenly.ui.detalhes.DetalhesPlantaViewModel
import com.bafigueiredo.greenly.ui.detalhes.DetalhesUiState
import com.bafigueiredo.greenly.ui.detalhes.MensagemDetalhes
import com.bafigueiredo.greenly.ui.detalhes.SimilaresUiState
import com.bafigueiredo.greenly.ui.minhasplantas.AbaColecao
import com.bafigueiredo.greenly.ui.minhasplantas.ColecaoUiState
import com.bafigueiredo.greenly.ui.minhasplantas.ContagemStatus
import com.bafigueiredo.greenly.ui.minhasplantas.MinhasPlantasViewModel
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Testes dos ViewModels com repositório REAL sobre fakes (disco e API simulados).
 * viewModelScope usa Dispatchers.Main; por isso trocamos o Main por um dispatcher de teste.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTest {

    private val agora = LocalDateTime.of(2026, 12, 3, 10, 0)

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun depois() = Dispatchers.resetMain()

    private fun repositorio(local: FakeLocal, remoto: FakeRemoto) =
        PlantasRepositoryImpl(local, remoto, { agora }, { 1_000L })

    /** Mantém o StateFlow "assinado" (como a UI faz), senão stateIn(WhileSubscribed) não atualiza. */
    private fun TestScope.assinar(fluxo: StateFlow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { fluxo.collect { } }
    }

    // ------------------------------------------------------------------ Minhas plantas

    @Test
    fun lista_vaziaDepoisContagemEGrupos() = runTest {
        val local = FakeLocal()
        val vm = MinhasPlantasViewModel(repositorio(local, FakeRemoto()), { agora }, 10_000_000L)
        assinar(vm.uiState)

        assertEquals(ColecaoUiState.Vazia, vm.uiState.value.colecao)

        local.colecao.value = PlantasSemente.criar(agora)
        val conteudo = vm.uiState.value.colecao as ColecaoUiState.Conteudo
        assertEquals(ContagemStatus(saudaveis = 3, atencao = 1, criticas = 1), conteudo.contagem)
        assertEquals(listOf("Quarto", "Sala"), conteudo.grupos.map { it.local })

        vm.selecionarAba(AbaColecao.LOCAIS)
        assertEquals(AbaColecao.LOCAIS, vm.uiState.value.aba)
    }

    // ------------------------------------------------------------------ Buscar

    @Test
    fun busca_validaAntesDeChamarAApi() = runTest {
        val remoto = FakeRemoto()
        val vm = BuscarPlantaViewModel(repositorio(FakeLocal(), remoto))
        assinar(vm.uiState)

        vm.aoMudarConsulta("a")
        vm.buscar()
        assertEquals(ErroConsulta.MUITO_CURTA, vm.uiState.value.erroConsulta)
        assertEquals(0, remoto.chamadasBusca)

        vm.aoMudarConsulta("fern")
        assertNull(vm.uiState.value.erroConsulta)
    }

    @Test
    fun busca_resultadosVazioErroEAdicionar() = runTest {
        val local = FakeLocal()
        val remoto = FakeRemoto()
        val vm = BuscarPlantaViewModel(repositorio(local, remoto))
        assinar(vm.uiState)

        remoto.buscaResultado = Result.success(
            listOf(PlantaResumo(1, "Fern", "Nephro a", null), PlantaResumo(2, "Fern 2", "Nephro b", null))
        )
        vm.aoMudarConsulta("fern")
        vm.buscar()
        val conteudo = vm.uiState.value.resultado as ResultadoBuscaUi.Conteudo
        assertEquals(2, conteudo.itens.size)
        assertTrue(conteudo.itens.none { it.naColecao })

        vm.aoToqueAdicionar(conteudo.itens[0].resumo)
        assertNotNull(vm.uiState.value.plantaParaAdicionar)
        vm.aoEscolherLocal("Sala")

        assertNull(vm.uiState.value.plantaParaAdicionar)
        assertEquals(1, local.colecao.value.size)
        assertTrue((vm.uiState.value.resultado as ResultadoBuscaUi.Conteudo).itens[0].naColecao)
        assertEquals(MensagemBusca.PlantaAdicionada("Fern", "Sala"), vm.uiState.value.mensagem)
        vm.aoExibirMensagem()
        assertNull(vm.uiState.value.mensagem)

        remoto.buscaResultado = Result.success(emptyList())
        vm.aoMudarConsulta("zzzz")
        vm.buscar()
        assertEquals(ResultadoBuscaUi.Vazio("zzzz"), vm.uiState.value.resultado)

        remoto.buscaResultado = Result.failure(ErroPlantas.LimiteExcedido())
        vm.aoMudarConsulta("rose")
        vm.buscar()
        assertTrue((vm.uiState.value.resultado as ResultadoBuscaUi.Erro).erro is ErroPlantas.LimiteExcedido)
    }

    @Test
    fun busca_novoLocalValidaECria() = runTest {
        val local = FakeLocal()
        val vm = BuscarPlantaViewModel(repositorio(local, FakeRemoto()))
        assinar(vm.uiState)

        vm.aoToqueAdicionar(PlantaResumo(1, "Fern", "N a", null))
        vm.aoCriarLocal("Sala")
        assertEquals(ErroNomeLocal.JA_EXISTE, vm.uiState.value.erroNovoLocal)

        vm.aoDigitarNovoLocal()
        assertNull(vm.uiState.value.erroNovoLocal)

        vm.aoCriarLocal("  home   office ")
        assertEquals("Home office", local.colecao.value.single().local)
        assertTrue("Home office" in vm.uiState.value.locais)
    }

    // ------------------------------------------------------------------ Detalhes

    @Test
    fun detalhes_plantaDaColecao_lembreteEConcluir() = runTest {
        val local = FakeLocal(PlantasSemente.criar(agora))
        val lembretes = FakeLembretes()
        val vm = DetalhesPlantaViewModel("lirio", repositorio(local, FakeRemoto()), lembretes)
        assinar(vm.uiState)

        assertTrue((vm.uiState.value as DetalhesUiState.Conteudo).planta.naColecao)

        vm.definirLembrete(TipoCuidado.REGA, true)
        assertEquals(listOf("lirio" to TipoCuidado.REGA), lembretes.agendados)
        assertEquals(
            MensagemDetalhes.LembreteAtivado(TipoCuidado.REGA),
            (vm.uiState.value as DetalhesUiState.Conteudo).mensagem
        )

        vm.concluirCuidado(TipoCuidado.REGA)             // com lembrete ativo, reagenda
        assertEquals(2, lembretes.agendados.size)

        vm.definirLembrete(TipoCuidado.REGA, false)
        assertEquals(listOf("lirio" to TipoCuidado.REGA), lembretes.cancelados)
    }

    @Test
    fun detalhes_catalogoAdicionarERemover() = runTest {
        val local = FakeLocal()
        val remoto = FakeRemoto().apply { detalhesResultado = { Result.success(plantaDoCatalogo(it, "Monstera")) } }
        val lembretes = FakeLembretes()
        val vm = DetalhesPlantaViewModel("perenual-155", repositorio(local, remoto), lembretes)
        assinar(vm.uiState)

        var estado = vm.uiState.value as DetalhesUiState.Conteudo
        assertFalse(estado.planta.naColecao)
        assertEquals("Monstera", estado.planta.nome)

        vm.adicionarAColecao("Sala")
        estado = vm.uiState.value as DetalhesUiState.Conteudo
        assertTrue(estado.planta.naColecao)
        assertEquals("Sala", estado.planta.local)

        vm.removerDaColecao()
        estado = vm.uiState.value as DetalhesUiState.Conteudo
        assertFalse(estado.planta.naColecao)              // continua mostrando a espécie
        assertTrue(local.colecao.value.isEmpty())
        assertEquals(2, lembretes.cancelados.size)
    }

    @Test
    fun detalhes_erroTentarNovamenteEIdInvalido() = runTest {
        val local = FakeLocal()
        val remoto = FakeRemoto().apply { detalhesResultado = { Result.failure(ErroPlantas.SemConexao()) } }
        val vm = DetalhesPlantaViewModel("perenual-9", repositorio(local, remoto), FakeLembretes())
        assinar(vm.uiState)

        assertTrue((vm.uiState.value as DetalhesUiState.Erro).erro is ErroPlantas.SemConexao)

        remoto.detalhesResultado = { Result.success(plantaDoCatalogo(it)) }
        vm.tentarNovamente()
        assertTrue(vm.uiState.value is DetalhesUiState.Conteudo)

        val invalido = DetalhesPlantaViewModel("lixo", repositorio(local, remoto), FakeLembretes())
        assinar(invalido.uiState)
        assertTrue((invalido.uiState.value as DetalhesUiState.Erro).erro is ErroPlantas.NaoEncontrado)
    }

    @Test
    fun detalhes_similaresSoCarregamSobDemanda() = runTest {
        val local = FakeLocal(PlantasSemente.criar(agora))
        val remoto = FakeRemoto().apply {
            buscaResultado = Result.success(
                listOf(PlantaResumo(1, "A", "Nephrolepis a", null), PlantaResumo(2, "B", "Nephrolepis b", null))
            )
        }
        val vm = DetalhesPlantaViewModel("samambaia", repositorio(local, remoto), FakeLembretes())
        assinar(vm.uiState)

        assertEquals(0, remoto.chamadasBusca)
        assertEquals(SimilaresUiState.Inicial, (vm.uiState.value as DetalhesUiState.Conteudo).similares)

        vm.carregarSimilares()
        vm.carregarSimilares()                            // segunda chamada não repete
        assertEquals(1, remoto.chamadasBusca)
        val similares = (vm.uiState.value as DetalhesUiState.Conteudo).similares as SimilaresUiState.Conteudo
        assertEquals(2, similares.itens.size)
    }
}
