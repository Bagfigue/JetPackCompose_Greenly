package com.bafigueiredo.greenly

import com.bafigueiredo.greenly.data.local.ColecaoLocalDataSource
import com.bafigueiredo.greenly.data.local.DetalheEmCache
import com.bafigueiredo.greenly.data.remote.CatalogoRemoteDataSource
import com.bafigueiredo.greenly.domain.Cuidado
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.domain.TipoCuidado
import com.bafigueiredo.greenly.notifications.LembreteScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Fakes em memória: permitem testar repositório e ViewModels sem Android, disco ou internet. */

class FakeLocal(inicial: List<Planta> = emptyList()) : ColecaoLocalDataSource {
    val colecao = MutableStateFlow(inicial)
    val locais = MutableStateFlow<List<String>>(emptyList())
    val cache = HashMap<String, DetalheEmCache>()
    private var sementeAplicada = false

    override fun observarColecao(): Flow<List<Planta>> = colecao

    override suspend fun transformarColecao(bloco: (List<Planta>) -> List<Planta>) {
        colecao.value = bloco(colecao.value)
    }

    override fun observarLocaisPersonalizados(): Flow<List<String>> = locais

    override suspend fun salvarLocalPersonalizado(nome: String) {
        locais.value = locais.value + nome
    }

    override suspend fun lerCacheDetalhes(id: String): DetalheEmCache? = cache[id]

    override suspend fun salvarCacheDetalhes(planta: Planta, salvoEmMs: Long) {
        cache[planta.id] = DetalheEmCache(planta, salvoEmMs)
    }

    override suspend fun aplicarSementeSeNecessario(semente: List<Planta>) {
        if (!sementeAplicada) {
            colecao.value = semente
            sementeAplicada = true
        }
    }
}

class FakeRemoto : CatalogoRemoteDataSource {
    var chamadasBusca = 0
    var chamadasDetalhes = 0
    var buscaResultado: Result<List<PlantaResumo>> = Result.success(emptyList())
    var detalhesResultado: (Int) -> Result<Planta> = { Result.failure(ErroPlantas.NaoEncontrado()) }

    override suspend fun buscar(consulta: String): Result<List<PlantaResumo>> {
        chamadasBusca++
        return buscaResultado
    }

    override suspend fun detalhes(perenualId: Int): Result<Planta> {
        chamadasDetalhes++
        return detalhesResultado(perenualId)
    }
}

class FakeLembretes : LembreteScheduler {
    val agendados = mutableListOf<Pair<String, TipoCuidado>>()
    val cancelados = mutableListOf<Pair<String, TipoCuidado>>()

    override fun agendar(planta: Planta, tipo: TipoCuidado) {
        agendados += planta.id to tipo
    }

    override fun cancelar(plantaId: String, tipo: TipoCuidado) {
        cancelados += plantaId to tipo
    }
}

fun plantaDoCatalogo(id: Int, nome: String = "Planta $id", cientifico: String = "Genus species$id") = Planta(
    id = Planta.idDoCatalogo(id),
    perenualId = id,
    nome = nome,
    nomeCientifico = cientifico,
    rega = Cuidado(7 * 24),
    adubacao = Cuidado(30 * 24)
)
