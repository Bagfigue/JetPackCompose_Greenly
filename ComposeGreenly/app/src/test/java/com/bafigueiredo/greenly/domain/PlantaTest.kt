package com.bafigueiredo.greenly.domain

import com.bafigueiredo.greenly.plantaDoCatalogo
import java.time.Duration
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantaTest {

    private val agora = LocalDateTime.of(2026, 12, 3, 10, 0)

    private fun planta(horasRega: Long, horasAdubacao: Long) = Planta(
        id = "x", nome = "X", nomeCientifico = "Xus yus", local = "Sala",
        rega = Cuidado(24, agora.minusHours(horasRega)),
        adubacao = Cuidado(24, agora.minusHours(horasAdubacao))
    )

    @Test
    fun status_saudavel_quandoNadaAtrasado() {
        assertEquals(StatusPlanta.SAUDAVEL, planta(1, 1).status(agora))
    }

    @Test
    fun status_atencao_quandoSoUmCuidadoAtrasado() {
        assertEquals(StatusPlanta.ATENCAO, planta(30, 1).status(agora))
        assertEquals(StatusPlanta.ATENCAO, planta(1, 30).status(agora))
    }

    @Test
    fun status_critico_quandoOsDoisAtrasados() {
        assertEquals(StatusPlanta.CRITICO, planta(30, 30).status(agora))
    }

    @Test
    fun cuidado_tempoRestanteNuncaFicaNegativo() {
        val c = Cuidado(24, agora)
        assertEquals(Duration.ofHours(14), c.tempoRestante(agora.plusHours(10)))
        assertEquals(Duration.ZERO, c.tempoRestante(agora.plusHours(100)))
    }

    @Test
    fun cuidado_progressoFicaEntreZeroECem() {
        val c = Cuidado(10, agora)
        assertEquals(0, c.progresso(agora))
        assertEquals(50, c.progresso(agora.plusHours(5)))
        assertEquals(100, c.progresso(agora.plusHours(50)))
    }

    @Test
    fun cuidado_semRegistroEstaPendente() {
        assertTrue(Cuidado(24).estaPendente(agora))
    }

    @Test
    fun cuidado_concluirReiniciaAContagem() {
        val atrasado = Cuidado(24, agora.minusHours(30))
        val concluido = atrasado.registrar(agora)
        assertTrue(atrasado.estaPendente(agora))
        assertFalse(concluido.estaPendente(agora))
        assertEquals(Duration.ofHours(24), concluido.tempoRestante(agora))
    }

    @Test(expected = IllegalArgumentException::class)
    fun cuidado_intervaloInvalido() {
        Cuidado(0)
    }

    @Test
    fun adicionar_defineLocalEReiniciaContagens() {
        val dentro = plantaDoCatalogo(1).adicionarA("Varanda", agora)
        assertTrue(dentro.naColecao)
        assertEquals("Varanda", dentro.local)
        assertEquals(Duration.ofHours(7 * 24), dentro.rega.tempoRestante(agora))
        assertEquals(StatusPlanta.SAUDAVEL, dentro.status(agora))
    }

    @Test
    fun remover_apagaLocalContagensELembretes() {
        val com = plantaDoCatalogo(1).adicionarA("Sala", agora)
            .let { it.copy(rega = it.rega.comLembrete(true)) }
        val sem = com.removerDaColecao()
        assertFalse(sem.naColecao)
        assertNull(sem.rega.ultimoRegistro)
        assertFalse(sem.rega.lembreteAtivo)
    }

    @Test
    fun genero_ePrimeiraPalavraDoNomeCientifico() {
        assertEquals("Nephrolepis", plantaDoCatalogo(1, cientifico = "Nephrolepis exaltata").genero)
    }

    @Test
    fun ids_doCatalogo() {
        assertEquals("perenual-12", Planta.idDoCatalogo(12))
        assertEquals(12, Planta.perenualIdDe("perenual-12"))
        assertNull(Planta.perenualIdDe("samambaia"))
        assertNull(Planta.perenualIdDe("perenual-abc"))
    }

    @Test
    fun semente_temOsTresStatus() {
        val status = PlantasSemente.criar(agora).map { it.status(agora) }.toSet()
        assertEquals(setOf(StatusPlanta.SAUDAVEL, StatusPlanta.ATENCAO, StatusPlanta.CRITICO), status)
    }
}
