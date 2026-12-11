package com.bafigueiredo.greenly.data.remote

import android.util.Log
import com.bafigueiredo.greenly.domain.ErroPlantas
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.PlantaResumo
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/** Fonte remota baseada na API do Perenual. Traduz exceções de rede/HTTP em [ErroPlantas]. */
class PerenualRemoteDataSource(
    /** Fábrica do cliente: só é chamada na primeira requisição, nunca na abertura do app. */
    private val apiProvider: () -> PerenualApi,
    private val chaveConfigurada: Boolean
) : CatalogoRemoteDataSource {

    override suspend fun buscar(consulta: String): Result<List<PlantaResumo>> = chamarApi {
        apiProvider().buscarEspecies(consulta, 1).data.mapNotNull { it.paraResumo() }
    }

    override suspend fun detalhes(perenualId: Int): Result<Planta> = chamarApi {
        apiProvider().detalhesDaEspecie(perenualId).paraPlanta(perenualId)
    }

    private suspend fun <T> chamarApi(bloco: suspend () -> T): Result<T> {
        if (!chaveConfigurada) return Result.failure(ErroPlantas.ChaveNaoConfigurada())

        return try {
            Result.success(bloco())
        } catch (e: CancellationException) {
            throw e // cancelamento NUNCA pode ser engolido: é como o scope encerra a coroutine
        } catch (e: HttpException) {
            Result.failure(e.paraErroPlantas())
        } catch (e: IOException) {
            Result.failure(ErroPlantas.SemConexao(e))
        } catch (e: SerializationException) {
            Result.failure(ErroPlantas.RespostaInvalida(e))
        } catch (e: IllegalArgumentException) {
            Result.failure(ErroPlantas.RespostaInvalida(e))
        } catch (e: LinkageError) {
            // Biblioteca incompatível (NoSuchMethodError etc.): vira erro na tela, não queda do app.
            Log.e(TAG, "Incompatibilidade entre bibliotecas de rede", e)
            Result.failure(ErroPlantas.RespostaInvalida(e))
        } catch (e: Exception) {
            Log.e(TAG, "Falha inesperada ao chamar a API", e)
            Result.failure(ErroPlantas.RespostaInvalida(e))
        }
    }

    private companion object {
        const val TAG = "Greenly"
    }

    private fun HttpException.paraErroPlantas(): ErroPlantas = when (code()) {
        401, 403 -> ErroPlantas.ChaveInvalida()
        404 -> ErroPlantas.NaoEncontrado()
        429 -> ErroPlantas.LimiteExcedido()
        else -> ErroPlantas.Servidor(code())
    }
}
