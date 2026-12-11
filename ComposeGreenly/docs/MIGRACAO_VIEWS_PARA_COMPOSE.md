# Migração: Views (XML) → Jetpack Compose

A Etapa 1 usava Activities, Fragments, ViewPager2 e layouts XML com ViewBinding. Na Etapa 2 tudo virou Compose.

| Etapa 1 (Views) | Etapa 2 (Compose) |
|---|---|
| `MinhasPlantasActivity` + `ViewPager2`/`TabLayout` + 2 Fragments | `MinhasPlantasScreen` + `SegmentedButton` (aba = estado do ViewModel) |
| `DetalhesPlanta` Activity + 2 Fragments | `DetalhesPlantaScreen` (uma `LazyColumn` com cabeçalho, abas e conteúdo) |
| `Intent` explícita com `putExtra(planta_id)` | **Navigation 3** com rotas tipadas (`DetalhesPlantaRota(plantaId)`) |
| `RecyclerView` + `ListAdapter` + `DiffUtil` | `LazyColumn`/`LazyRow` com `key` estável |
| Layouts XML + `include`/`inflate` de componentes | Composables reutilizáveis (`ui/components`) |
| ViewBinding | Não existe mais: o Compose não usa binding |
| Estado nas Views/Fragments (`onResume` recarrega) | `UiState` em `StateFlow` + `collectAsStateWithLifecycle` (reativo) |
| `PlantasData` (mock em memória) | `PlantasRepository` + DataStore (disco) + API do Perenual |
| `Handler` a cada segundo no Fragment | `rememberAgora()` com `repeatOnLifecycle` |
| `Lembretes` (object) + receiver | `LembreteScheduler` (interface) + `LembretesAndroid` + ação "Concluir" |
| Tema XML Material 3 + AppCompat | `GreenlyTheme` (Material 3 do Compose); XML só para o tema da janela |

## O que foi removido
`res/layout/*`, `res/color/*`, `res/values/styles.xml`, Fragments, adapters, `MainActivity` antiga (que só abria outra Activity),
dependências `appcompat`, `material` (Views), `constraintlayout`, `activity-ktx` e `viewBinding`.

## Mudanças de comportamento
- A coleção agora é **persistida**: sobrevive ao fechar o app (antes voltava ao estado inicial).
- O catálogo deixou de ser fixo: as plantas vêm da **API**; as "similares" são espécies do mesmo gênero.
- O **+** deixou de ser um aviso: leva à busca e à escolha de local.
- A lista (Minhas plantas) deixou de depender de `onResume`: ela é reativa ao disco.
- Os 5 itens do mock viraram **dados de exemplo** criados só na primeira execução.

## Reaproveitado da Etapa 1
Modelo `Planta`/`Cuidado` e suas regras (status, contagem, progresso), textos, paleta e fontes do design, imagens e ícones.

> Dica: marque a versão da Etapa 1 no Git antes de substituir (`git tag etapa1-views`) para poder consultá-la depois.
