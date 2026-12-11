package com.bafigueiredo.greenly.domain

/**
 * Erros esperados ao falar com a API. A UI traduz cada tipo em uma mensagem amigável.
 * Nunca guardam a chave da API nem a URL completa (para não vazar segredo em logs).
 */
sealed class ErroPlantas(mensagem: String, causa: Throwable? = null) : Exception(mensagem, causa) {
    class ChaveNaoConfigurada : ErroPlantas("API key not configured")
    class ChaveInvalida : ErroPlantas("API key rejected (401/403)")
    class LimiteExcedido : ErroPlantas("Daily request limit reached (429)")
    class SemConexao(causa: Throwable? = null) : ErroPlantas("No network connection", causa)
    class NaoEncontrado : ErroPlantas("Not found (404)")
    class Servidor(val codigo: Int) : ErroPlantas("Server error ($codigo)")
    class RespostaInvalida(causa: Throwable? = null) : ErroPlantas("Unexpected response format", causa)
}

/** Converte qualquer falha em um [ErroPlantas] (falhas desconhecidas viram "resposta inválida"). */
fun Throwable.comoErroPlantas(): ErroPlantas = this as? ErroPlantas ?: ErroPlantas.RespostaInvalida(this)
