package com.bafigueiredo.greenly.data.local

import com.bafigueiredo.greenly.domain.Planta
import kotlinx.coroutines.flow.Flow

/** Detalhes de uma espécie guardados localmente, com o momento em que foram salvos (para o TTL). */
data class DetalheEmCache(val planta: Planta, val salvoEmMs: Long)

/**
 * Contrato da fonte de dados LOCAL (coleção do usuário, locais criados por ele e cache de
 * detalhes). O repositório só conhece esta interface; em testes usamos um fake em memória.
 */
interface ColecaoLocalDataSource {

    fun observarColecao(): Flow<List<Planta>>

    /** Lê, transforma e grava a coleção de forma atômica. */
    suspend fun transformarColecao(bloco: (List<Planta>) -> List<Planta>)

    fun observarLocaisPersonalizados(): Flow<List<String>>

    suspend fun salvarLocalPersonalizado(nome: String)

    suspend fun lerCacheDetalhes(id: String): DetalheEmCache?

    suspend fun salvarCacheDetalhes(planta: Planta, salvoEmMs: Long)

    /** Grava as plantas de exemplo apenas na primeira execução do app. */
    suspend fun aplicarSementeSeNecessario(semente: List<Planta>)
}
