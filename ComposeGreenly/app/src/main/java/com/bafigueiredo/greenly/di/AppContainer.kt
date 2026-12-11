package com.bafigueiredo.greenly.di

import android.app.Application
import android.util.Log
import com.bafigueiredo.greenly.BuildConfig
import com.bafigueiredo.greenly.data.PlantasRepository
import com.bafigueiredo.greenly.data.PlantasRepositoryImpl
import com.bafigueiredo.greenly.data.local.DataStoreColecaoLocalDataSource
import com.bafigueiredo.greenly.data.local.greenlyDataStore
import com.bafigueiredo.greenly.data.remote.PerenualApi
import com.bafigueiredo.greenly.data.remote.PerenualClient
import com.bafigueiredo.greenly.data.remote.PerenualRemoteDataSource
import com.bafigueiredo.greenly.notifications.LembreteScheduler
import com.bafigueiredo.greenly.notifications.LembretesAndroid
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json

/**
 * Injeção de dependência MANUAL: um único lugar que monta o grafo de objetos do app
 * (sem Hilt/Koin, para manter o projeto simples). Vive tanto quanto o processo.
 */
class AppContainer(application: Application) {

    /**
     * Falha numa tarefa de fundo é registrada no Logcat e NÃO derruba o app
     * (sem este tratador, uma exceção solta em Dispatchers.Default encerra o processo).
     */
    private val tratadorDeErros = CoroutineExceptionHandler { _, erro ->
        Log.e("Greenly", "Erro em tarefa de fundo", erro)
    }

    /** Escopo para trabalho que precisa sobreviver às telas (ex.: botão "Concluir" da notificação). */
    val escopoDaAplicacao = CoroutineScope(SupervisorJob() + Dispatchers.Default + tratadorDeErros)

    private val json = Json {
        ignoreUnknownKeys = true   // campos novos da API não quebram o app
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val chave = BuildConfig.PERENUAL_API_KEY

    private val api: PerenualApi by lazy { PerenualClient.criarApi(json, chave) }

    val repositorio: PlantasRepository = PlantasRepositoryImpl(
        local = DataStoreColecaoLocalDataSource(application.greenlyDataStore, json),
        remoto = PerenualRemoteDataSource(
            // `lazy`: o cliente HTTP só é montado quando a primeira busca acontece.
            apiProvider = { api },
            chaveConfigurada = chave.isNotBlank()
        )
    )

    val lembretes: LembreteScheduler = LembretesAndroid(application)
}
