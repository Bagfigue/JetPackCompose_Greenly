package com.bafigueiredo.greenly.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacaoTest {

    @Test
    fun consulta_regras() {
        assertEquals(ErroConsulta.VAZIA, validarConsulta("   "))
        assertEquals(ErroConsulta.MUITO_CURTA, validarConsulta("a"))
        assertEquals(ErroConsulta.MUITO_LONGA, validarConsulta("x".repeat(51)))
        assertNull(validarConsulta("  fern "))
        assertNull(validarConsulta("ab"))
    }

    @Test
    fun nomeDeLocal_regras() {
        val existentes = listOf("Sala", "Quarto")
        assertEquals(ErroNomeLocal.VAZIO, validarNomeLocal("  ", existentes))
        assertEquals(ErroNomeLocal.MUITO_CURTO, validarNomeLocal("a", existentes))
        assertEquals(ErroNomeLocal.MUITO_LONGO, validarNomeLocal("a".repeat(21), existentes))
        assertEquals(ErroNomeLocal.CARACTERES_INVALIDOS, validarNomeLocal("sala<script>", existentes))
        assertEquals(ErroNomeLocal.JA_EXISTE, validarNomeLocal("  sala ", existentes))
        assertNull(validarNomeLocal("Home office", existentes))
        assertNull(validarNomeLocal("Área de serviço", existentes))
    }

    @Test
    fun nomeDeLocal_normaliza() {
        assertEquals("Home office", normalizarNomeLocal("  home   office "))
    }
}
