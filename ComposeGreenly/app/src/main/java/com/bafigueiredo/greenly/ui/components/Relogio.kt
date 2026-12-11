package com.bafigueiredo.greenly.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bafigueiredo.greenly.R
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.delay

/**
 * Relógio que "bate" a cada [intervaloMs] enquanto a tela está visível (STARTED) e PARA quando o
 * app vai para segundo plano (repeatOnLifecycle): não gasta bateria à toa.
 * Devolve um State: só quem LÊ o valor recompõe a cada batida.
 */
@Composable
fun rememberAgora(intervaloMs: Long = 1_000L): State<LocalDateTime> {
    val agora = remember { mutableStateOf(LocalDateTime.now()) }
    val ciclo = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(ciclo, intervaloMs) {
        ciclo.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                agora.value = LocalDateTime.now()
                delay(intervaloMs)
            }
        }
    }
    return agora
}

/** Contagem regressiva: "6d 23h 59m 58s" ou, no último dia, "23h 59m 58s". */
fun Context.formatarTempo(tempo: Duration): String {
    if (tempo.isZero) return getString(R.string.tempo_agora)

    val dias = tempo.toDays()
    val horas = tempo.toHours() % 24
    val minutos = tempo.toMinutes() % 60
    val segundos = tempo.seconds % 60

    return if (dias > 0) {
        getString(R.string.tempo_com_dias, dias, horas, minutos, segundos)
    } else {
        getString(R.string.tempo_sem_dias, horas, minutos, segundos)
    }
}
