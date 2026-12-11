package com.bafigueiredo.greenly.domain

/** Regras de validação dos formulários. Funções puras: fáceis de testar. */

enum class ErroConsulta { VAZIA, MUITO_CURTA, MUITO_LONGA }

const val CONSULTA_TAMANHO_MINIMO = 2
const val CONSULTA_TAMANHO_MAXIMO = 50

fun validarConsulta(texto: String): ErroConsulta? {
    val limpo = texto.trim()
    return when {
        limpo.isEmpty() -> ErroConsulta.VAZIA
        limpo.length < CONSULTA_TAMANHO_MINIMO -> ErroConsulta.MUITO_CURTA
        limpo.length > CONSULTA_TAMANHO_MAXIMO -> ErroConsulta.MUITO_LONGA
        else -> null
    }
}

enum class ErroNomeLocal { VAZIO, MUITO_CURTO, MUITO_LONGO, CARACTERES_INVALIDOS, JA_EXISTE }

const val LOCAL_TAMANHO_MINIMO = 2
const val LOCAL_TAMANHO_MAXIMO = 20

private val PADRAO_NOME_LOCAL = Regex("^[\\p{L}\\p{N} \\-]+$")

/** Remove espaços sobrando ("  sala   de estar " -> "Sala de estar"). */
fun normalizarNomeLocal(nome: String): String =
    nome.trim().replace(Regex("\\s+"), " ").replaceFirstChar { it.uppercase() }

fun validarNomeLocal(nome: String, existentes: List<String>): ErroNomeLocal? {
    val limpo = normalizarNomeLocal(nome)
    return when {
        limpo.isEmpty() -> ErroNomeLocal.VAZIO
        limpo.length < LOCAL_TAMANHO_MINIMO -> ErroNomeLocal.MUITO_CURTO
        limpo.length > LOCAL_TAMANHO_MAXIMO -> ErroNomeLocal.MUITO_LONGO
        !PADRAO_NOME_LOCAL.matches(limpo) -> ErroNomeLocal.CARACTERES_INVALIDOS
        existentes.any { it.equals(limpo, ignoreCase = true) } -> ErroNomeLocal.JA_EXISTE
        else -> null
    }
}
