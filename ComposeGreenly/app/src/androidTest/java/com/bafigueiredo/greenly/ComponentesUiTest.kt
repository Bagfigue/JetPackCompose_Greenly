package com.bafigueiredo.greenly

import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.bafigueiredo.greenly.domain.Cuidado
import com.bafigueiredo.greenly.domain.ErroConsulta
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.StatusPlanta
import com.bafigueiredo.greenly.ui.buscar.BuscarPlantaContent
import com.bafigueiredo.greenly.ui.buscar.BuscarUiState
import com.bafigueiredo.greenly.ui.buscar.ResultadoBuscaUi
import com.bafigueiredo.greenly.ui.components.CardCuidado
import com.bafigueiredo.greenly.ui.components.EstadoErro
import com.bafigueiredo.greenly.ui.components.ItemPlantaCard
import com.bafigueiredo.greenly.ui.theme.GreenlyTheme
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Testes de interface dos componentes (rodam em emulador/aparelho: ./gradlew connectedDebugAndroidTest). */
class ComponentesUiTest {

    @get:Rule
    val regra = createComposeRule()

    private val planta = com.bafigueiredo.greenly.domain.PlantasSemente
        .criar(LocalDateTime.now()).first { it.id == "samambaia" }

    @Test
    fun itemDaLista_ehLidoComoUmaFraseEClicavel() {
        var cliques = 0
        regra.setContent {
            GreenlyTheme {
                ItemPlantaCard(planta = planta, status = StatusPlanta.SAUDAVEL, aoClicar = { cliques++ })
            }
        }

        regra.onNodeWithContentDescription("Samambaia, status Saudável, em Sala").assertIsDisplayed()
        regra.onNodeWithContentDescription("Samambaia, status Saudável, em Sala").performClick()
        assertEquals(1, cliques)
    }

    @Test
    fun cardDeCuidado_botaoConcluirEsinoChamamCallbacks() {
        var concluiu = false
        var alternou = false
        regra.setContent {
            GreenlyTheme {
                CardCuidado(
                    titulo = "Próxima Rega",
                    cuidado = Cuidado(24, LocalDateTime.now().minusHours(1)),
                    agora = { LocalDateTime.now() },
                    aoConcluir = { concluiu = true },
                    aoAlternarLembrete = { alternou = true }
                )
            }
        }

        regra.onNodeWithText("Concluído").performClick()
        regra.onNodeWithContentDescription("Ativar lembrete: Próxima Rega").performClick()

        assertTrue(concluiu)
        assertTrue(alternou)
    }

    @Test
    fun buscar_mostraMensagemDeValidacaoEEstadoInicial() {
        regra.setContent {
            GreenlyTheme {
                BuscarPlantaContent(
                    estado = BuscarUiState(
                        consulta = "a",
                        erroConsulta = ErroConsulta.MUITO_CURTA,
                        resultado = ResultadoBuscaUi.Inicial
                    ),
                    aoMudarConsulta = {}, aoBuscar = {}, aoToqueAdicionar = {}, aoEscolherLocal = {},
                    aoCriarLocal = {}, aoDigitarNovoLocal = {}, aoDispensarEscolhaDeLocal = {},
                    aoExibirMensagem = {}, aoVoltar = {}, aoAbrirPlanta = {}
                )
            }
        }

        regra.onNodeWithText("Digite pelo menos 2 letras").assertIsDisplayed()
        regra.onNodeWithText("Comece pesquisando").assertIsDisplayed()
    }

    @Test
    fun buscar_digitarChamaAoMudarConsulta() {
        var digitado = ""
        regra.setContent {
            GreenlyTheme {
                BuscarPlantaContent(
                    estado = BuscarUiState(),
                    aoMudarConsulta = { digitado = it }, aoBuscar = {}, aoToqueAdicionar = {}, aoEscolherLocal = {},
                    aoCriarLocal = {}, aoDigitarNovoLocal = {}, aoDispensarEscolhaDeLocal = {},
                    aoExibirMensagem = {}, aoVoltar = {}, aoAbrirPlanta = {}
                )
            }
        }

        regra.onNodeWithText("Pesquise o nome").performTextInput("fern")
        assertEquals("fern", digitado)
    }

    @Test
    fun erroDeApi_mostraTextoEspecificoEBotaoDeRetentativa() {
        var tentou = false
        regra.setContent {
            GreenlyTheme { EstadoErro(ErroPlantas.SemConexao(), aoTentarNovamente = { tentou = true }) }
        }

        regra.onNodeWithText("Sem conexão").assertIsDisplayed()
        regra.onNodeWithText("Tentar novamente").performClick()
        assertTrue(tentou)
    }

    @Test
    fun erroDeChave_naoOfereceRetentativa() {
        regra.setContent {
            GreenlyTheme { EstadoErro(ErroPlantas.ChaveNaoConfigurada(), aoTentarNovamente = {}) }
        }

        regra.onNodeWithText("Chave da API não configurada").assertIsDisplayed()
        regra.onNodeWithText("Tentar novamente").assertDoesNotExist()
    }
}
