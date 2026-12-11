package com.bafigueiredo.greenly.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bafigueiredo.greenly.domain.Planta
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/** Uma única instância de DataStore por processo (arquivo "greenly.preferences_pb"). */
val Context.greenlyDataStore: DataStore<Preferences> by preferencesDataStore(name = "greenly")

/**
 * Implementação com Jetpack DataStore (Preferences). A coleção e o cache são guardados como
 * JSON em chaves de texto; `store.data` é um Flow, então a UI reage a qualquer gravação.
 */
class DataStoreColecaoLocalDataSource(
    private val store: DataStore<Preferences>,
    private val json: Json
) : ColecaoLocalDataSource {

    private object Chaves {
        val COLECAO = stringPreferencesKey("colecao_v1")
        val LOCAIS = stringSetPreferencesKey("locais_personalizados_v1")
        val CACHE = stringPreferencesKey("cache_detalhes_v1")
        val SEMENTE = booleanPreferencesKey("semente_aplicada_v1")
    }

    /** Falha de leitura de disco vira "sem dados" em vez de derrubar a tela. */
    private val dados: Flow<Preferences> = store.data.catch { erro ->
        if (erro is IOException) emit(emptyPreferences()) else throw erro
    }

    override fun observarColecao(): Flow<List<Planta>> =
        dados.map { lerColecao(it) }.distinctUntilChanged()

    override suspend fun transformarColecao(bloco: (List<Planta>) -> List<Planta>) {
        store.edit { prefs ->
            prefs[Chaves.COLECAO] = codificarColecao(bloco(lerColecao(prefs)))
        }
    }

    override fun observarLocaisPersonalizados(): Flow<List<String>> =
        dados.map { (it[Chaves.LOCAIS] ?: emptySet()).toList() }.distinctUntilChanged()

    override suspend fun salvarLocalPersonalizado(nome: String) {
        store.edit { prefs ->
            prefs[Chaves.LOCAIS] = (prefs[Chaves.LOCAIS] ?: emptySet()) + nome
        }
    }

    override suspend fun lerCacheDetalhes(id: String): DetalheEmCache? {
        val prefs = dados.first()
        return lerCache(prefs).entradas
            .firstOrNull { it.planta.id == id }
            ?.let { DetalheEmCache(it.planta.paraDominio(), it.salvoEmMs) }
    }

    override suspend fun salvarCacheDetalhes(planta: Planta, salvoEmMs: Long) {
        store.edit { prefs ->
            val nova = EntradaCache(planta.paraEntity(), salvoEmMs)
            val entradas = (lerCache(prefs).entradas.filterNot { it.planta.id == planta.id } + nova)
                .sortedByDescending { it.salvoEmMs }
                .take(LIMITE_CACHE)
            prefs[Chaves.CACHE] = json.encodeToString(CacheArmazenado.serializer(), CacheArmazenado(entradas))
        }
    }

    override suspend fun aplicarSementeSeNecessario(semente: List<Planta>) {
        store.edit { prefs ->
            if (prefs[Chaves.SEMENTE] != true) {
                if (prefs[Chaves.COLECAO] == null) prefs[Chaves.COLECAO] = codificarColecao(semente)
                prefs[Chaves.SEMENTE] = true
            }
        }
    }

    // ------------------------------------------------------------------ JSON

    private fun lerColecao(prefs: Preferences): List<Planta> {
        val texto = prefs[Chaves.COLECAO] ?: return emptyList()
        return try {
            json.decodeFromString(ColecaoArmazenada.serializer(), texto).plantas.map { it.paraDominio() }
        } catch (e: Exception) {
            emptyList() // dado corrompido: melhor abrir vazio do que travar
        }
    }

    private fun codificarColecao(plantas: List<Planta>): String =
        json.encodeToString(ColecaoArmazenada.serializer(), ColecaoArmazenada(plantas.map { it.paraEntity() }))

    private fun lerCache(prefs: Preferences): CacheArmazenado {
        val texto = prefs[Chaves.CACHE] ?: return CacheArmazenado()
        return try {
            json.decodeFromString(CacheArmazenado.serializer(), texto)
        } catch (e: Exception) {
            CacheArmazenado()
        }
    }

    private companion object {
        const val LIMITE_CACHE = 40
    }
}
