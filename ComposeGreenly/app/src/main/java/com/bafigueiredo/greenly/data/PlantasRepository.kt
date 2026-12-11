package com.bafigueiredo.greenly.data

import com.bafigueiredo.greenly.data.local.ColecaoLocalDataSource
import com.bafigueiredo.greenly.data.remote.CatalogoRemoteDataSource
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.PlantaResumo
import com.bafigueiredo.greenly.domain.PlantasSemente
import com.bafigueiredo.greenly.domain.TipoCuidado
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Única porta de entrada de dados para os ViewModels. Esconde de onde vêm os dados
 * (disco ou API) e implementa a política de cache.
 */
interface PlantasRepository {

    // ---- coleção do usuário (fonte da verdade: disco; expostas como Flow reativo)
    fun observarColecao(): Flow<List<Planta>>
    fun observarPlanta(id: String): Flow<Planta?>
    fun observarLocais(): Flow<List<String>>

    // ---- catálogo remoto (API)
    suspend fun buscarNoCatalogo(consulta: String): Result<List<PlantaResumo>>
    suspend fun detalhesDoCatalogo(perenualId: Int): Result<Planta>
    suspend fun similaresDe(planta: Planta): Result<List<PlantaResumo>>

    // ---- alterações locais
    suspend fun adicionarDoResumo(resumo: PlantaResumo, local: String): Planta
    suspend fun adicionar(planta: Planta, local: String)
    suspend fun remover(id: String)
    suspend fun concluirCuidado(id: String, tipo: TipoCuidado): Planta?
    suspend fun definirLembrete(id: String, tipo: TipoCuidado, ativo: Boolean): Planta?
    suspend fun adicionarLocal(nome: String)

    suspend fun garantirDadosIniciais()
}

/**
 * Política de cache:
 *  - Detalhes de espécie: guardados no disco por 7 dias (TTL). Dentro do prazo, não chamam a API
 *    (economiza o limite diário do plano gratuito). Se a API falhar (offline, limite excedido)
 *    e existir cópia vencida, ela é usada mesmo assim ("stale-if-error", estilo offline-first).
 *  - Buscas por nome: cache em memória por 10 minutos.
 *  - A coleção do usuário nunca depende da rede: fica toda no disco.
 */
class PlantasRepositoryImpl(
    private val local: ColecaoLocalDataSource,
    private val remoto: CatalogoRemoteDataSource,
    private val relogio: () -> LocalDateTime = { LocalDateTime.now() },
    private val agoraMs: () -> Long = { System.currentTimeMillis() }
) : PlantasRepository {

    private val cacheDeBuscas = HashMap<String, Pair<Long, List<PlantaResumo>>>()

    // ------------------------------------------------------------------ leitura reativa

    override fun observarColecao(): Flow<List<Planta>> = local.observarColecao()

    override fun observarPlanta(id: String): Flow<Planta?> =
        local.observarColecao().map { lista -> lista.firstOrNull { it.id == id } }.distinctUntilChanged()

    override fun observarLocais(): Flow<List<String>> =
        combine(local.observarLocaisPersonalizados(), local.observarColecao()) { personalizados, colecao ->
            (LOCAIS_PADRAO + personalizados + colecao.mapNotNull { it.local })
                .distinctBy { it.lowercase() }
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
        }

    // ------------------------------------------------------------------ catálogo remoto

    override suspend fun buscarNoCatalogo(consulta: String): Result<List<PlantaResumo>> {
        val termo = consulta.trim()
        val chave = termo.lowercase()

        val emCache = cacheDeBuscas[chave]
        if (emCache != null && agoraMs() - emCache.first < TTL_BUSCA_MS) {
            return Result.success(emCache.second)
        }

        val resultado = remoto.buscar(termo)
        resultado.onSuccess { cacheDeBuscas[chave] = agoraMs() to it }
        return resultado
    }

    override suspend fun detalhesDoCatalogo(perenualId: Int): Result<Planta> {
        val id = Planta.idDoCatalogo(perenualId)
        val emCache = local.lerCacheDetalhes(id)

        if (emCache != null && agoraMs() - emCache.salvoEmMs < TTL_DETALHES_MS) {
            return Result.success(emCache.planta)
        }

        val resultado = remoto.detalhes(perenualId)

        if (resultado.isSuccess) {
            local.salvarCacheDetalhes(resultado.getOrThrow(), agoraMs())
            return resultado
        }

        // API falhou: se houver cópia vencida, é melhor mostrá-la do que um erro.
        return if (emCache != null) Result.success(emCache.planta) else resultado
    }

    override suspend fun similaresDe(planta: Planta): Result<List<PlantaResumo>> {
        val genero = planta.genero
        if (genero.length < 2) return Result.success(emptyList())

        return buscarNoCatalogo(genero).map { lista ->
            lista.filter { it.id != planta.id }.take(MAXIMO_SIMILARES)
        }
    }

    // ------------------------------------------------------------------ alterações locais

    override suspend fun adicionarDoResumo(resumo: PlantaResumo, local: String): Planta {
        // Tenta enriquecer com os detalhes completos; se falhar, adiciona com os dados do resumo.
        val base = detalhesDoCatalogo(resumo.perenualId).getOrNull() ?: resumo.paraPlantaBasica()
        val nova = base.adicionarA(local, relogio())
        inserirSeNaoExiste(nova)
        return nova
    }

    override suspend fun adicionar(planta: Planta, local: String) {
        inserirSeNaoExiste(planta.adicionarA(local, relogio()))
    }

    override suspend fun remover(id: String) {
        local.transformarColecao { lista -> lista.filterNot { it.id == id } }
    }

    override suspend fun concluirCuidado(id: String, tipo: TipoCuidado): Planta? =
        alterarPlanta(id) { it.comCuidado(tipo, it.cuidado(tipo).registrar(relogio())) }

    override suspend fun definirLembrete(id: String, tipo: TipoCuidado, ativo: Boolean): Planta? =
        alterarPlanta(id) { it.comCuidado(tipo, it.cuidado(tipo).comLembrete(ativo)) }

    override suspend fun adicionarLocal(nome: String) {
        local.salvarLocalPersonalizado(nome)
    }

    override suspend fun garantirDadosIniciais() {
        local.aplicarSementeSeNecessario(PlantasSemente.criar(relogio()))
    }

    // ------------------------------------------------------------------ auxiliares

    private suspend fun inserirSeNaoExiste(nova: Planta) {
        local.transformarColecao { lista ->
            if (lista.any { it.id == nova.id }) lista else lista + nova
        }
    }

    private suspend fun alterarPlanta(id: String, alteracao: (Planta) -> Planta): Planta? {
        var atualizada: Planta? = null
        local.transformarColecao { lista ->
            lista.map { planta ->
                if (planta.id == id) alteracao(planta).also { atualizada = it } else planta
            }
        }
        return atualizada
    }

    companion object {
        val LOCAIS_PADRAO: List<String> = listOf("Cozinha", "Quarto", "Quintal", "Sala", "Varanda")

        const val TTL_BUSCA_MS: Long = 10L * 60 * 1000
        const val TTL_DETALHES_MS: Long = 7L * 24 * 60 * 60 * 1000
        const val MAXIMO_SIMILARES = 10
    }
}
