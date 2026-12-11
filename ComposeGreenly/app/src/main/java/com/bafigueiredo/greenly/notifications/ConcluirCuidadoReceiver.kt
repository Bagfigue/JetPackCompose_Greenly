package com.bafigueiredo.greenly.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bafigueiredo.greenly.GreenlyApplication
import com.bafigueiredo.greenly.domain.TipoCuidado
import kotlinx.coroutines.launch

/**
 * Trata o botão "Concluir" da notificação: registra a rega/adubação sem abrir o app.
 * `goAsync()` mantém o receiver vivo até a gravação em disco terminar.
 */
class ConcluirCuidadoReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val plantaId = intent.getStringExtra(LembretesAndroid.EXTRA_PLANTA_ID) ?: return
        val tipo = intent.getStringExtra(LembretesAndroid.EXTRA_TIPO)
            ?.let { runCatching { TipoCuidado.valueOf(it) }.getOrNull() }
            ?: return

        val container = (context.applicationContext as GreenlyApplication).containerOuNull ?: return
        val pendente = goAsync()

        container.escopoDaAplicacao.launch {
            try {
                val nova = container.repositorio.concluirCuidado(plantaId, tipo)
                if (nova != null && nova.cuidado(tipo).lembreteAtivo) {
                    container.lembretes.agendar(nova, tipo) // reprograma e apaga a notificação atual
                } else {
                    container.lembretes.cancelar(plantaId, tipo) // só apaga a notificação
                }
            } finally {
                pendente.finish()
            }
        }
    }
}
