package com.bafigueiredo.greenly.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/*
 * Rotas do Navigation 3. Cada rota é uma chave tipada e @Serializable: assim a pilha de telas
 * (back stack) é salva e restaurada sozinha após rotação ou recriação do processo.
 */

@Serializable
data object MinhasPlantasRota : NavKey

@Serializable
data object BuscarPlantaRota : NavKey

@Serializable
data class DetalhesPlantaRota(val plantaId: String) : NavKey
