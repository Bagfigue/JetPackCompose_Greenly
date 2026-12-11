package com.bafigueiredo.greenly.data

import com.bafigueiredo.greenly.FakeLocal
import com.bafigueiredo.greenly.FakeRemoto
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.ImagemPlanta
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.domain.PlantasSemente
import com.bafigueiredo.greenly.domain.StatusPlanta
import com.bafigueiredo.greenly.domain.TipoCuidado
import com.bafigueiredo.greenly.plantaDoCatalogo
import java.time.LocalDateTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantasRepositoryTest {

    private val agora = LocalDateTime.of(2026, 12, 3, 10, 0)

    private fun repositorio(
        local: FakeLocal,
        remoto: FakeRemoto,
        tempoMs: () -> Long = { 1_000L }
    ) = PlantasRepositoryImpl(local, remoto, { agora }, tempoMs)

    @Test
    fun sementeAplicadaUmaSoVez() = runTest {
        val local = FakeLocal()
        val repo = repositorio(local, FakeRemoto())
        repo.garantirDadosIniciais()
        repo.garantirDadosIniciais()
        assertEquals(5, local.colecao.value.size)
        assertNotNull(repo.observarPlanta("lirio").first())
        assertNull(repo.observarPlanta("nao-existe").first())
    }

    @Test
    fun locais_combinamPadraoPersonalizadosEUsadosSemDuplicar() = runTest {
        val local = FakeLocal(PlantasSemente.criar(agora))
        local.locais.value = listOf("home office", "SALA")
        val locais = repositorio(local, FakeRemoto()).observarLocais().first()
        assertEquals(listOf("Cozinha", "home office", "Quarto", "Quintal", "Sala", "Varanda"), locais)
    }

    @Test
    fun busca_usaCachePorDezMinutos() = runTest {
        var tempo = 0L
        val remoto = FakeRemoto().apply { buscaResultado = Result.success(listOf(PlantaResumo(1, "A", "A a", null))) }
        val repo = repositorio(FakeLocal(), remoto) { tempo }

        repo.buscarNoCatalogo("Fern")
        repo.buscarNoCatalogo("  fern ")
        assertEquals(1, remoto.chamadasBusca)

        tempo = PlantasRepositoryImpl.TTL_BUSCA_MS + 1
        repo.buscarNoCatalogo("fern")
        assertEquals(2, remoto.chamadasBusca)
    }

    @Test
    fun busca_falhaNaoEntraNoCache() = runTest {
        val remoto = FakeRemoto().apply { buscaResultado = Result.failure(ErroPlantas.SemConexao()) }
        val repo = repositorio(FakeLocal(), remoto)
        assertTrue(repo.buscarNoCatalogo("x").isFailure)

        remoto.buscaResultado = Result.success(listOf(PlantaResumo(1, "A", "A a", null)))
        assertTrue(repo.buscarNoCatalogo("x").isSuccess)
        assertEquals(2, remoto.chamadasBusca)
    }

    @Test
    fun detalhes_usamCacheEServemCopiaVencidaSeAApiFalhar() = runTest {
        var tempo = 0L
        val remoto = FakeRemoto().apply { detalhesResultado = { Result.success(plantaDoCatalogo(it)) } }
        val repo = repositorio(FakeLocal(), remoto) { tempo }

        assertTrue(repo.detalhesDoCatalogo(7).isSuccess)
        repo.detalhesDoCatalogo(7)
        assertEquals(1, remoto.chamadasDetalhes)                    // segunda veio do cache

        tempo = PlantasRepositoryImpl.TTL_DETALHES_MS + 5
        remoto.detalhesResultado = { Result.failure(ErroPlantas.SemConexao()) }
        assertEquals("perenual-7", repo.detalhesDoCatalogo(7).getOrThrow().id)   // stale-if-error
        assertTrue(repo.detalhesDoCatalogo(99).isFailure)                        // sem cache: erro
    }

    @Test
    fun similares_excluemAPropriaELimitamEm10() = runTest {
        val remoto = FakeRemoto().apply {
            buscaResultado = Result.success((1..15).map { PlantaResumo(it, "P$it", "G s$it", null) })
        }
        val repo = repositorio(FakeLocal(), remoto)
        val planta = plantaDoCatalogo(3, cientifico = "Genus x")

        val similares = repo.similaresDe(planta).getOrThrow()

        assertEquals(10, similares.size)
        assertTrue(similares.none { it.id == planta.id })
        assertTrue(repo.similaresDe(planta.copy(nomeCientifico = "")).getOrThrow().isEmpty())
    }

    @Test
    fun adicionarDoResumo_enriqueceOuCaiNoResumo_eNaoDuplica() = runTest {
        val local = FakeLocal()
        val remoto = FakeRemoto()
        val repo = repositorio(local, remoto)
        val resumo = PlantaResumo(5, "Fern", "Nephro x", "https://i/x.jpg")

        val basica = repo.adicionarDoResumo(resumo, "Sala")           // detalhes falham -> usa o resumo
        assertEquals("Fern", basica.nome)
        assertEquals(ImagemPlanta.Remota("https://i/x.jpg"), basica.imagem)

        repo.adicionarDoResumo(resumo, "Quarto")
        assertEquals(1, local.colecao.value.size)

        remoto.detalhesResultado = { Result.success(plantaDoCatalogo(it, nome = "Detalhada")) }
        assertEquals("Detalhada", repo.adicionarDoResumo(PlantaResumo(6, "X", "Y z", null), "Varanda").nome)
    }

    @Test
    fun concluirCuidadoEDefinirLembrete() = runTest {
        val local = FakeLocal(PlantasSemente.criar(agora))
        val repo = repositorio(local, FakeRemoto())

        val concluida = repo.concluirCuidado("lirio", TipoCuidado.REGA)!!
        assertEquals(agora, concluida.rega.ultimoRegistro)
        assertEquals(StatusPlanta.ATENCAO, concluida.status(agora))   // ainda falta a adubação

        assertTrue(repo.definirLembrete("lirio", TipoCuidado.ADUBACAO, true)!!.adubacao.lembreteAtivo)
        assertNull(repo.concluirCuidado("nao-existe", TipoCuidado.REGA))
    }

    @Test
    fun remover_tiraDaColecao() = runTest {
        val local = FakeLocal(PlantasSemente.criar(agora))
        repositorio(local, FakeRemoto()).remover("lirio")
        assertEquals(4, local.colecao.value.size)
    }
}
