# Testes

## Unitários (JVM) — `./gradlew testDebugUnitTest`

| Arquivo | O que verifica |
|---|---|
| `domain/PlantaTest` | Status (saudável/atenção/crítico), contagem regressiva, progresso, concluir, adicionar/remover da coleção, ids, plantas de exemplo |
| `domain/ValidacaoTest` | Regras do formulário de busca e do nome de local (vazio, curto, longo, caracteres inválidos, duplicado) |
| `data/PerenualMapperTest` | JSON **real** da API: campos desconhecidos, imagem `upgrade_access`, avisos de plano gratuito, tradução, intervalo de rega |
| `data/PlantasRepositoryTest` | Cache de busca (10 min), cache de detalhes (7 dias) e *stale-if-error*, similares, adicionar sem duplicar, concluir, lembrete, locais |
| `ui/ViewModelsTest` | Os 3 ViewModels com repositório real sobre fakes: estados (vazio/conteúdo/erro), validação, adicionar/remover, retry, similares sob demanda, agendamento de lembretes |

Técnicas: **fakes** em memória (`Fakes.kt`) no lugar de disco, API e AlarmManager; `Dispatchers.setMain` com dispatcher de teste;
`runTest` e `backgroundScope` para manter o `StateFlow` "assinado" como a UI faz.

## Interface (Compose) — `./gradlew connectedDebugAndroidTest`
`ComponentesUiTest` (emulador/aparelho): item da lista lido como uma frase e clicável, card de cuidado (Concluído e sino),
validação visível no formulário de busca, digitação, erro de API com e sem botão de tentar novamente.

## Manual (roteiro rápido)
1. Abrir o app → 5 plantas de exemplo; contadores 3 / 1 / 1; aba **Locais** agrupa por local.
2. **+** → buscar "fern" → toque no **+** de um resultado → escolher/criar um local → aparece na lista.
3. Abrir uma planta → **Concluído** reinicia a contagem; ligar o **sino** (aceitar permissão) → notificação com ação **Concluir**.
4. **Sobre a planta** → plantas similares → abrir uma → **Adicionar às minhas plantas**.
5. Girar a tela e ativar modo avião para conferir rotação e erro de conexão.
