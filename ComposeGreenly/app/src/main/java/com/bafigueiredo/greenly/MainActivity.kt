package com.bafigueiredo.greenly

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bafigueiredo.greenly.ui.components.EstadoMensagem
import com.bafigueiredo.greenly.ui.navigation.GreenlyNavHost
import com.bafigueiredo.greenly.ui.theme.GreenlyTheme

/**
 * Única Activity do app (as "telas" são composables navegados pelo Navigation 3).
 * `singleTop` + [onNewIntent]: tocar numa notificação com o app aberto não cria outra instância.
 */
class MainActivity : ComponentActivity() {

    /** Planta a abrir vinda de uma notificação (deep link). Null = nenhuma pendente. */
    private var plantaParaAbrir by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Desenha por trás das barras do sistema; ícones claros porque o fundo é escuro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // Só na primeira criação: numa recriação (rotação) a Intent antiga ainda existe e abriria de novo.
        if (savedInstanceState == null) {
            plantaParaAbrir = intent.getStringExtra(EXTRA_PLANTA_ID)
        }

        val aplicacao = application as GreenlyApplication

        setContent {
            GreenlyTheme {
                // Surface = fundo verde SEMPRE opaco por baixo de tudo (nunca "tela preta")
                // e define a cor padrão dos textos.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val erro = aplicacao.erroDeInicializacao
                    if (erro != null) {
                        // Falha ao iniciar: mostra o motivo em vez de uma tela vazia.
                        EstadoMensagem(
                            titulo = stringResource(R.string.erro_inicializacao_titulo),
                            mensagem = stringResource(R.string.erro_inicializacao_mensagem) +
                                    "\n\n${erro.javaClass.simpleName}: ${erro.message}"
                        )
                    } else {
                        GreenlyNavHost(
                            container = aplicacao.container,
                            plantaParaAbrir = plantaParaAbrir,
                            aoConsumirPlantaParaAbrir = { plantaParaAbrir = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        plantaParaAbrir = intent.getStringExtra(EXTRA_PLANTA_ID)
    }

    companion object {
        const val EXTRA_PLANTA_ID = "planta_id"
    }
}
