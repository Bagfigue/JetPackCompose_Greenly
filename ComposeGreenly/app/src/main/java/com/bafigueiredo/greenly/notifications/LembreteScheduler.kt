package com.bafigueiredo.greenly.notifications

import com.bafigueiredo.greenly.domain.Planta
import com.bafigueiredo.greenly.domain.TipoCuidado

/** Contrato para agendar/cancelar lembretes. Em testes, um fake substitui a versão Android. */
interface LembreteScheduler {
    fun agendar(planta: Planta, tipo: TipoCuidado)
    fun cancelar(plantaId: String, tipo: TipoCuidado)
}
