package com.bafigueiredo.greenly.data.remote

import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.PlantaResumo

/**
 * Contrato da fonte de dados REMOTA (catálogo de espécies). Devolve [Result] com
 * [com.bafigueiredo.greenly.domain.ErroPlantas] em caso de falha, para o repositório e a UI
 * tratarem erros sem conhecer Retrofit/HTTP.
 */
interface CatalogoRemoteDataSource {
    suspend fun buscar(consulta: String): Result<List<PlantaResumo>>
    suspend fun detalhes(perenualId: Int): Result<Planta>
}
