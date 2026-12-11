package com.bafigueiredo.greenly.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bafigueiredo.greenly.MainActivity
import com.bafigueiredo.greenly.R
import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.TipoCuidado
import java.time.ZoneId

/**
 * Lembretes de rega/adubação com AlarmManager + notificação.
 *
 * - [agendar] programa um alarme para o vencimento. Se o cuidado JÁ venceu, avisa na hora.
 * - Ao disparar, o [LembreteReceiver] chama [notificar].
 * - A notificação tem um botão "Concluir" ([ConcluirCuidadoReceiver]) e, ao ser tocada,
 *   abre os detalhes da planta (deep link para a [MainActivity]).
 * - Alarme "inexato" (setAndAllowWhileIdle): não exige permissão especial, mas o Android pode
 *   atrasar um pouco o disparo para economizar bateria.
 */
class LembretesAndroid(context: Context) : LembreteScheduler {

    private val contexto = context.applicationContext

    override fun agendar(planta: Planta, tipo: TipoCuidado) {
        // Remove aviso e alarme anteriores antes de programar o novo.
        cancelar(planta.id, tipo)

        val vencimentoMs = planta.cuidado(tipo)
            .proximoRegistro()
            ?.atZone(ZoneId.systemDefault())
            ?.toInstant()
            ?.toEpochMilli()

        if (vencimentoMs == null || vencimentoMs <= System.currentTimeMillis()) {
            notificar(contexto, planta.id, planta.nome, tipo)
            return
        }

        contexto.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            vencimentoMs,
            intentDoAlarme(contexto, planta.id, planta.nome, tipo)
        )
    }

    override fun cancelar(plantaId: String, tipo: TipoCuidado) {
        contexto.getSystemService(AlarmManager::class.java)
            .cancel(intentDoAlarme(contexto, plantaId, "", tipo))
        contexto.getSystemService(NotificationManager::class.java)
            .cancel(codigo(plantaId, tipo))
    }

    companion object {

        private const val CANAL_ID = "lembretes_cuidados"

        const val EXTRA_PLANTA_ID = "lembrete_planta_id"
        const val EXTRA_PLANTA_NOME = "lembrete_planta_nome"
        const val EXTRA_TIPO = "lembrete_tipo"

        /** No Android 13+ é preciso a permissão POST_NOTIFICATIONS; antes disso, não. */
        fun temPermissao(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED

        fun notificar(context: Context, plantaId: String, plantaNome: String, tipo: TipoCuidado) {
            val ctx = context.applicationContext
            if (!temPermissao(ctx)) return

            val gerenciador = ctx.getSystemService(NotificationManager::class.java)
            // Criar o canal várias vezes não tem efeito: o Android ignora se já existir.
            gerenciador.createNotificationChannel(
                NotificationChannel(
                    CANAL_ID,
                    ctx.getString(R.string.canal_lembretes_nome),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )

            val codigo = codigo(plantaId, tipo)

            val abrirDetalhes = PendingIntent.getActivity(
                ctx,
                codigo,
                Intent(ctx, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_PLANTA_ID, plantaId)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val concluir = PendingIntent.getBroadcast(
                ctx,
                "$codigo-concluir".hashCode(),
                Intent(ctx, ConcluirCuidadoReceiver::class.java)
                    .putExtra(EXTRA_PLANTA_ID, plantaId)
                    .putExtra(EXTRA_TIPO, tipo.name),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val titulo = if (tipo == TipoCuidado.REGA) R.string.notif_titulo_rega else R.string.notif_titulo_adubacao
            val texto = if (tipo == TipoCuidado.REGA) R.string.notif_texto_rega else R.string.notif_texto_adubacao

            val notificacao = NotificationCompat.Builder(ctx, CANAL_ID)
                .setSmallIcon(R.drawable.ic_plant)
                .setContentTitle(ctx.getString(titulo))
                .setContentText(ctx.getString(texto, plantaNome))
                .setContentIntent(abrirDetalhes)
                .setAutoCancel(true)
                .addAction(
                    NotificationCompat.Action.Builder(
                        R.drawable.ic_check,
                        ctx.getString(R.string.notif_acao_concluir),
                        concluir
                    ).build()
                )
                .build()

            gerenciador.notify(codigo, notificacao)
        }

        private fun intentDoAlarme(
            ctx: Context,
            plantaId: String,
            plantaNome: String,
            tipo: TipoCuidado
        ): PendingIntent {
            val intent = Intent(ctx, LembreteReceiver::class.java)
                .putExtra(EXTRA_PLANTA_ID, plantaId)
                .putExtra(EXTRA_PLANTA_NOME, plantaNome)
                .putExtra(EXTRA_TIPO, tipo.name)

            return PendingIntent.getBroadcast(
                ctx,
                codigo(plantaId, tipo),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }

        /** Um código único por planta + tipo de cuidado (identifica alarme e notificação). */
        private fun codigo(plantaId: String, tipo: TipoCuidado): Int = "$plantaId-${tipo.name}".hashCode()
    }
}
