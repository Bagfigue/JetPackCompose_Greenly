package com.bafigueiredo.greenly.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.bafigueiredo.greenly.di.AppContainer
import com.bafigueiredo.greenly.ui.buscar.BuscarPlantaScreen
import com.bafigueiredo.greenly.ui.buscar.BuscarPlantaViewModel
import com.bafigueiredo.greenly.ui.detalhes.DetalhesPlantaScreen
import com.bafigueiredo.greenly.ui.detalhes.DetalhesPlantaViewModel
import com.bafigueiredo.greenly.ui.minhasplantas.MinhasPlantasScreen
import com.bafigueiredo.greenly.ui.minhasplantas.MinhasPlantasViewModel

/**
 * Grafo de navegação. A pilha começa em "Minhas plantas"; navegar = empilhar uma rota,
 * voltar = remover a última. Cada entrada tem o seu próprio ViewModel (rememberViewModelStoreNavEntryDecorator),
 * descartado quando a tela sai da pilha.
 */
@Composable
fun GreenlyNavHost(
    container: AppContainer,
    plantaParaAbrir: String?,
    aoConsumirPlantaParaAbrir: () -> Unit
) {
    val pilha = rememberNavBackStack(MinhasPlantasRota)

    fun abrirDetalhes(plantaId: String) {
        // Evita empilhar a mesma planta duas vezes seguidas (ex.: toque repetido).
        val topo = pilha.lastOrNull() as? DetalhesPlantaRota
        if (topo?.plantaId != plantaId) pilha.add(DetalhesPlantaRota(plantaId))
    }

    fun voltar() {
        // Nunca esvazia a pilha: a última tela é sempre "Minhas plantas".
        if (pilha.size > 1) pilha.removeLastOrNull()
    }

    // Deep link de notificação: empilha os detalhes da planta.
    LaunchedEffect(plantaParaAbrir) {
        if (plantaParaAbrir != null) {
            abrirDetalhes(plantaParaAbrir)
            aoConsumirPlantaParaAbrir()
        }
    }

    NavDisplay(
        modifier = Modifier.fillMaxSize(),
        backStack = pilha,
        onBack = { voltar() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {

            entry<MinhasPlantasRota> {
                val viewModel = viewModel<MinhasPlantasViewModel>(
                    factory = viewModelFactory {
                        initializer { MinhasPlantasViewModel(container.repositorio) }
                    }
                )
                MinhasPlantasScreen(
                    viewModel = viewModel,
                    aoAbrirPlanta = { abrirDetalhes(it) },
                    aoAdicionar = { pilha.add(BuscarPlantaRota) }
                )
            }

            entry<BuscarPlantaRota> {
                val viewModel = viewModel<BuscarPlantaViewModel>(
                    factory = viewModelFactory {
                        initializer { BuscarPlantaViewModel(container.repositorio) }
                    }
                )
                BuscarPlantaScreen(
                    viewModel = viewModel,
                    aoVoltar = { voltar() },
                    aoAbrirPlanta = { abrirDetalhes(it) }
                )
            }

            entry<DetalhesPlantaRota> { rota ->
                val viewModel = viewModel<DetalhesPlantaViewModel>(
                    factory = viewModelFactory {
                        initializer {
                            DetalhesPlantaViewModel(rota.plantaId, container.repositorio, container.lembretes)
                        }
                    }
                )
                DetalhesPlantaScreen(
                    viewModel = viewModel,
                    aoVoltar = { voltar() },
                    aoAbrirPlanta = { abrirDetalhes(it) }
                )
            }
        }
    )
}
