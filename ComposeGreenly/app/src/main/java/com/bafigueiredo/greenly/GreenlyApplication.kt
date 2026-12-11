package com.bafigueiredo.greenly

import android.app.Application
import android.util.Log
import com.bafigueiredo.greenly.di.AppContainer
import kotlinx.coroutines.launch

class GreenlyApplication : Application() {

    lateinit var container: AppContainer
        private set

    /**
     * Se algo falhar ao montar o app, guardamos o erro em vez de deixar o processo morrer:
     * a [MainActivity] mostra a mensagem na tela (em vez de uma tela preta sem explicação).
     */
    var erroDeInicializacao: Throwable? = null
        private set

    /** Container pronto, ou null se a inicialização falhou (usado pelos BroadcastReceivers). */
    val containerOuNull: AppContainer?
        get() = if (::container.isInitialized) container else null

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Iniciando o Greenly")

        try {
            container = AppContainer(this)
        } catch (e: Throwable) {
            Log.e(TAG, "Falha ao montar o container do app", e)
            erroDeInicializacao = e
            return
        }

        // Primeira execução: grava as plantas de exemplo (nas seguintes não faz nada).
        container.escopoDaAplicacao.launch {
            try {
                container.repositorio.garantirDadosIniciais()
            } catch (e: Exception) {
                Log.e(TAG, "Falha ao gravar as plantas de exemplo", e)
            }
        }
    }

    private companion object {
        const val TAG = "Greenly"
    }
}
