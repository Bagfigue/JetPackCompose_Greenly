# Arquitetura

O Greenly segue **MVVM com fluxo de dados unidirecional (UDF)** e camadas separadas:

```
┌──────────────────────────── ui ────────────────────────────┐
│  Screen (Compose, sem regra de negócio)                     │
│     ▲ UiState (StateFlow)            │ eventos (funções)    │
│     │                                ▼                      │
│  ViewModel  ── decide estado e executa ações                │
└───────────────┬─────────────────────────────────────────────┘
                │ PlantasRepository (interface)
┌───────────────▼────────────── data ─────────────────────────┐
│  PlantasRepositoryImpl  — política de cache                 │
│     ├─ ColecaoLocalDataSource   (DataStore)  ← fonte da verdade da coleção
│     └─ CatalogoRemoteDataSource (Retrofit → API Perenual)   │
└───────────────┬─────────────────────────────────────────────┘
                │ modelos
┌───────────────▼────────────── domain ───────────────────────┐
│  Planta, Cuidado, ErroPlantas, validações (Kotlin puro)     │
└─────────────────────────────────────────────────────────────┘
```

Regra de dependência: `ui → data → domain`. O `domain` não conhece Android, Retrofit nem Compose, por
isso é testado em JVM puro.

## Estado e fluxo unidirecional

- Cada tela tem um **`UiState`** imutável exposto como `StateFlow` e consumido com `collectAsStateWithLifecycle`.
- A UI **só envia eventos** (`aoBuscar()`, `aoEscolherLocal(...)`, …); quem altera o estado é o ViewModel.
- Estados visuais explícitos (sealed interfaces): **carregando · vazio · conteúdo · erro** (e *inicial* na busca).
- Cada tela é dividida em **`XxxScreen`** (liga ViewModel) e **`XxxContent`** (sem estado, só desenha), o que facilita testes e *previews*.
- Mensagens passageiras (*snackbar*) ficam no `UiState` e são "consumidas" depois de exibidas, então sobrevivem à rotação sem repetir.
- ViewModels não usam `Context`: expõem tipos (`enum`/`sealed`) e a UI os traduz em strings/ícones (`ui/components/Mensagens.kt`).

### Tempo real sem poluir o ViewModel
- A contagem regressiva é desenhada por `rememberAgora()`, um relógio que **só roda com a tela visível**
  (`repeatOnLifecycle(STARTED)`). `CardCuidado` recebe `agora` como **lambda lida só dentro dele**, então a cada segundo recompõe apenas o card.
- Na lista, um relógio de 1 min no ViewModel reavalia os status (uma rega pode vencer sem nenhuma gravação).

## Navegação (Navigation 3)

Rotas tipadas e `@Serializable` (`ui/navigation/Rotas.kt`): `MinhasPlantasRota`, `BuscarPlantaRota`, `DetalhesPlantaRota(plantaId)`.
A pilha (`rememberNavBackStack`) é salva sozinha e `rememberViewModelStoreNavEntryDecorator` dá a **cada entrada o seu ViewModel**,
descartado quando a tela sai da pilha. Detalhes de uma planta similar empilham outra instância de detalhes.
A notificação faz *deep link*: `MainActivity` (`singleTop`) recebe o id e empilha os detalhes.

## Persistência (DataStore)

`DataStoreColecaoLocalDataSource` guarda em `Preferences`: a coleção (JSON), os locais criados pelo usuário (conjunto de textos),
o cache de detalhes (JSON) e a marca "plantas de exemplo já criadas". Pontos importantes:
- `store.data` é um `Flow`: qualquer gravação atualiza as telas abertas.
- `store.edit { }` é **atômico** (ler-transformar-gravar sem corrida).
- Modelos de armazenamento (`ColecaoJson.kt`) são **separados do domínio** e todos os campos novos têm valor padrão (evolução de formato sem quebrar dados antigos).
- JSON corrompido ou falha de disco viram "sem dados" em vez de travar.

## Política de cache (`PlantasRepositoryImpl`)

| Dado | Onde | Validade | Se a API falhar |
|---|---|---|---|
| Coleção do usuário | disco | permanente | — (nunca depende da rede) |
| Detalhes de espécie | disco | 7 dias | usa a cópia vencida (*stale-if-error*) |
| Busca por nome / similares | memória | 10 min | erro exibido; falhas **não** entram no cache |

## Assincronia e cancelamento

- Toda chamada de rede/disco é `suspend`, executada em `viewModelScope` (cancelada ao sair da tela).
- Uma nova busca **cancela a anterior** (`Job.cancel()`): resultado antigo nunca sobrescreve o novo.
- A camada remota **relança `CancellationException`** (nunca a engole) e converte `HttpException`/`IOException`/erros de JSON em `ErroPlantas`.
- Trabalho que precisa sobreviver às telas (botão **Concluir** da notificação) usa o escopo da aplicação + `goAsync()`.

## Notificações

`LembreteScheduler` (interface) → `LembretesAndroid`: `AlarmManager.setAndAllowWhileIdle` agenda o vencimento; `LembreteReceiver`
mostra a notificação; `ConcluirCuidadoReceiver` trata a ação "Concluir". Se o cuidado já venceu ao ligar o sino, avisa na hora.
No Android 13+ a permissão `POST_NOTIFICATIONS` é pedida no momento em que o usuário liga o sino.
Como é uma interface, os testes usam um `FakeLembretes`.

## Injeção de dependência

`AppContainer` (criado em `GreenlyApplication`) monta o grafo manualmente (sem Hilt/Koin). Os ViewModels são criados com `viewModelFactory { initializer { … } }`
dentro de cada `entry` da navegação, recebendo o repositório (e o id da planta, quando existe).

## Segurança

- A chave da API vem de `local.properties`/variável de ambiente, **não é versionada** e é injetada em `BuildConfig`.
- Interceptor acrescenta `?key=` em todas as requisições; **não há log de HTTP** (a chave iria na URL).
- Os erros (`ErroPlantas`) nunca carregam a chave nem a URL.
- Entradas do usuário (busca e nome de local) são validadas e normalizadas antes de uso.
- Receivers e a Activity de detalhes não são exportados (exceto a launcher).
