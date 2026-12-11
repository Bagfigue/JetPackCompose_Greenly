package com.bafigueiredo.greenly.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.bafigueiredo.greenly.domain.TipoCuidado

/** Recebe o alarme agendado por [LembretesAndroid.agendar] e mostra a notificação. */
class LembreteReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val plantaId = intent.getStringExtra(LembretesAndroid.EXTRA_PLANTA_ID) ?: return
        val plantaNome = intent.getStringExtra(LembretesAndroid.EXTRA_PLANTA_NOME) ?: return
        val tipo = intent.getStringExtra(LembretesAndroid.EXTRA_TIPO)
            ?.let { runCatching { TipoCuidado.valueOf(it) }.getOrNull() }
            ?: return

        LembretesAndroid.notificar(context, plantaId, plantaNome, tipo)
    }
}
