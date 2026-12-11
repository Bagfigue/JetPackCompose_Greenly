# Greenly 🌱

Aplicativo Android, 100% **Jetpack Compose**, para cuidar das plantas de casa: monte sua coleção
(buscando espécies no catálogo do [Perenual](https://perenual.com/docs/api)), acompanhe quando regar
e adubar cada planta com contagens regressivas em tempo real e receba lembretes por notificação.

> Disciplina **Programação Mobile 1** — **Etapa 2: Jetpack Compose, API remota e persistência local.**
> A Etapa 1 (Views em XML + Intents) foi migrada; veja [`docs/MIGRACAO_VIEWS_PARA_COMPOSE.md`](docs/MIGRACAO_VIEWS_PARA_COMPOSE.md).

## O que o app faz

| Tela | O que tem |
|---|---|
| **Minhas Plantas** | Duas visões: **Minhas plantas** (resumo de quantas estão *Saudáveis*, em *Atenção* ou *Críticas* + lista com status e local) e **Locais** (plantas agrupadas por local). Botão **+** para adicionar. |
| **Encontre uma planta** | Formulário de busca com validação, resultados vindos da **API do Perenual** (com estados de carregando, vazio e erro), botão **+** em cada resultado e folha **"Escolha o local da planta"** (com opção de criar um local novo). |
| **Detalhes da planta** | Foto, nome científico e tags. Aba **Visão geral**: contagens regressivas de **rega** e **adubação**, botão **Concluído**, sino de **lembrete** (notificação) e botão **Adicionar/Remover** da coleção. Aba **Sobre a planta**: descrição, detalhes e **plantas similares** (navegáveis e adicionáveis). |

- **Status:** *Saudável* = nada atrasado · *Atenção* = rega **ou** adubação atrasada · *Crítico* = rega **e** adubação atrasadas.
- **Notificações:** ao ligar o sino, o app avisa quando o cuidado vence. A notificação tem o botão **Concluir** (registra sem abrir o app) e, ao ser tocada, abre os detalhes da planta.
- **Offline:** a coleção fica salva no aparelho (DataStore) e funciona sem internet. Detalhes de espécies já vistas ficam em cache por 7 dias.
- Na **primeira execução** o app cria 5 plantas de exemplo (para não abrir vazio e poder ser demonstrado sem internet). Elas podem ser removidas normalmente.

## Como rodar

**Requisitos:** Android Studio atual (compatível com o AGP 9.4.1 de `gradle/libs.versions.toml`), JDK embutido do Android Studio, aparelho/emulador com **Android 12 (API 31) ou superior**.

1. Abra a pasta do projeto no Android Studio e aguarde o *Gradle Sync* (precisa de internet na primeira vez).
2. **Configure a chave da API** (veja abaixo). *Sem chave o app compila e abre normalmente*; só a busca online mostra um aviso explicando o que falta.
3. Escolha um emulador/aparelho e clique em **Run ▶**.
4. No Android 13+, aceite a permissão de notificações quando ligar um lembrete.

### Chave da API do Perenual (segredo)

1. Crie uma conta gratuita e copie sua chave em <https://perenual.com/user/developer>.
2. Copie `local.properties.example` para **`local.properties`** (na raiz do projeto) e preencha:
   ```properties
   PERENUAL_API_KEY=sua_chave_aqui
   ```
   Alternativa: defina a variável de ambiente `PERENUAL_API_KEY` antes de abrir o Gradle/Android Studio.
3. Sincronize o Gradle e rode o app.

`local.properties` (e `.env`) estão no `.gitignore`: **a chave nunca deve ser enviada ao repositório**.
Para entregar o projeto ao professor, envie o arquivo `local.properties` com a chave **separadamente** do código.

> A API tem requisições diárias limitadas no plano gratuito. Para garantir, foram enviadas mais de uma. Além disso, mantive alguns dados mockados
> para que seja possível avaliar o app caso a chave não funcione.

## Estrutura do projeto

```
app/src/main/java/com/bafigueiredo/greenly/
├── MainActivity.kt · GreenlyApplication.kt     Única Activity; Application que monta o container
├── di/AppContainer.kt                          Injeção de dependência manual
├── domain/                                     Modelos imutáveis, erros e validações (Kotlin puro)
├── data/
│   ├── PlantasRepository.kt                    Repositório + política de cache
│   ├── local/                                  DataStore (coleção, locais, cache de detalhes)
│   └── remote/                                 Retrofit + DTOs tolerantes + mapeamento
├── notifications/                              Lembretes (AlarmManager + notificação com ação)
└── ui/
    ├── theme/                                  Cores, tipografia (Syne / JetBrains Mono) e tema
    ├── components/                             Composables reutilizáveis
    ├── navigation/                             Rotas e NavDisplay (Navigation 3)
    └── minhasplantas · buscar · detalhes/      Tela = ViewModel (+UiState) + Screen
```

Detalhes e diagramas em [`docs/ARQUITETURA.md`](docs/ARQUITETURA.md).

## Bibliotecas externas

| Biblioteca | Para que serve neste projeto |
|---|---|
| **Jetpack Compose** (BOM, UI, Material 3) | Toda a interface, de forma declarativa. |
| **Activity Compose** | `setContent`, edge-to-edge e pedido de permissões (`rememberLauncherForActivityResult`). |
| **Navigation 3** (`navigation3-runtime/ui`) | Navegação entre telas com rotas tipadas e pilha salva automaticamente. |
| **Lifecycle** (`viewmodel-compose`, `runtime-compose`, `viewmodel-navigation3`) | `ViewModel` por tela, `collectAsStateWithLifecycle` e escopo de ViewModel por entrada da navegação. |
| **DataStore Preferences** | Persistência local reativa (`Flow`) da coleção, dos locais e do cache. |
| **Kotlin Coroutines** | Operações assíncronas (rede, disco) e `Flow`; cancelamento de buscas antigas. |
| **kotlinx.serialization** (+ plugin) | JSON da API, JSON salvo no disco e rotas `@Serializable` do Navigation 3. |
| **Retrofit** + `converter-kotlinx-serialization` | Cliente HTTP declarativo para a API do Perenual. |
| **OkHttp** | Camada HTTP do Retrofit (timeouts e interceptor que acrescenta a chave). |
| **Coil 3** (`coil-compose`, `coil-network-okhttp`) | Carregar fotos das plantas por URL, com placeholder e fallback de erro. |
| **JUnit**, **kotlinx-coroutines-test**, **Compose UI Test** | Testes unitários e de interface. |

## Testes

```bash
./gradlew testDebugUnitTest          # unitários (JVM): domínio, mapper JSON, repositório, ViewModels
./gradlew connectedDebugAndroidTest  # interface (Compose) — precisa de emulador/aparelho
```

O que cada um cobre: [`docs/TESTES.md`](docs/TESTES.md).

## API do Perenual — resumo

- Endpoints usados: `GET /api/v2/species-list?q=` (busca) e `GET /api/v2/species/details/{id}` (detalhes).
- O plano **gratuito** tem limite diário de requisições; por isso a busca só dispara ao confirmar, há cache e o app trata o erro `429`.
- Os nomes e a descrição vêm **em inglês**; o app traduz rótulos (luz, rega, tipo, dificuldade) para português.

Mais em [`docs/API_PERENUAL.md`](docs/API_PERENUAL.md).

## Acessibilidade

Descrições para leitores de tela em ícones e imagens informativas; itens de lista lidos como uma frase;
títulos marcados como cabeçalhos; mensagens de erro/vazio anunciadas (*live region*); alvos de toque ≥ 48 dp;
textos em `sp` (acompanham o tamanho de fonte do sistema) e contraste de cores conferido (WCAG AA).

## Solução de problemas

**Tela preta ou app que não abre**

1. **Desinstale a versão anterior** do app no emulador (a Etapa 1 usa o mesmo `applicationId`) e rode de novo.
2. Se algo falhar ao iniciar, o app agora **mostra o erro na própria tela** ("Não foi possível iniciar o Greenly") em vez de ficar preto. Copie esse texto.
3. Abra o **Logcat** do Android Studio, escolha o seu app, nível **Error**, e procure por `AndroidRuntime` ou pela tag `Greenly`. Envie as linhas do erro.
4. Emulador: no *Device Manager* use **Cold Boot Now** (ou **Wipe Data**). Prefira uma imagem **Google APIs x86_64 com API 34, 35 ou 36**, com *Graphics: Hardware* (ou *Automatic*) e pelo menos 2 GB de RAM.
5. No Android Studio: **Build > Clean Project**, depois **Build > Rebuild Project** e **File > Sync Project with Gradle Files**.

**A busca mostra "Chave da API não configurada"**: crie o `local.properties` com `PERENUAL_API_KEY=...` e sincronize o Gradle (veja "Chave da API"). A coleção funciona normalmente sem a chave.

**Notificação não aparece**: no Android 13+ aceite a permissão; alarmes futuros podem atrasar alguns minutos (alarme inexato). Se a rega já estiver vencida, o aviso aparece na hora.

## Limitações conhecidas

- A chave da API fica no APK (ver aviso acima).
- Os alarmes de lembrete são inexatos (o Android pode atrasar um pouco) e **não sobrevivem a reinício do aparelho**.
- A coleção guarda **uma entrada por espécie** (não é possível ter duas "Samambaias" separadas).
- A descrição das espécies vem em inglês (limitação da API), não consegui encontrar uma em português com os dados que precisava.
- Detalhes de espécies de ID alto podem vir limitados no plano gratuito; o app mostra o que houver.
- Perfil e Câmera, que aparecem no design original, **não fazem parte** desta entrega.
