package com.bafigueiredo.greenly.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints do Perenual (v2) usados pelo app. A chave (`key`) NÃO aparece aqui: ela é
 * acrescentada a toda requisição por um interceptor em [PerenualClient].
 * Documentação: https://perenual.com/docs/api
 */
interface PerenualApi {

    /** Busca espécies pelo nome comum ou científico. */
    @GET("species-list")
    suspend fun buscarEspecies(
        @Query("q") consulta: String,
        @Query("page") pagina: Int
    ): EspeciesListaDto

    /** Detalhes de uma espécie. */
    @GET("species/details/{id}")
    suspend fun detalhesDaEspecie(@Path("id") id: Int): EspecieDetalhesDto
}

object PerenualClient {

    const val URL_BASE = "https://perenual.com/api/v2/"

    fun criarApi(json: Json, chave: String): PerenualApi {

        // Acrescenta ?key=... em toda chamada. Não há interceptor de log de propósito:
        // a chave vai na URL e jamais deve aparecer no Logcat.
        val adicionarChave = Interceptor { cadeia ->
            val original = cadeia.request()
            val urlComChave = original.url.newBuilder()
                .addQueryParameter("key", chave)
                .build()
            cadeia.proceed(original.newBuilder().url(urlComChave).build())
        }

        val cliente = OkHttpClient.Builder()
            .addInterceptor(adicionarChave)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(cliente)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(PerenualApi::class.java)
    }
}
