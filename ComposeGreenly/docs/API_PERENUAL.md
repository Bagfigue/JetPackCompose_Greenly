# Integração com a API do Perenual

Documentação oficial: <https://perenual.com/docs/api> · Chave gratuita: <https://perenual.com/user/developer>

## Endpoints usados

Base: `https://perenual.com/api/v2/` — a chave vai no parâmetro `key`, acrescentado por um interceptor do OkHttp
(`PerenualClient`), nunca escrito nas chamadas.

| Uso no app | Requisição | Campos lidos |
|---|---|---|
| Buscar plantas | `GET species-list?q={texto}&page=1` | `data[].id`, `common_name`, `scientific_name[]`, `genus`, `default_image` |
| Detalhes da espécie | `GET species/details/{id}` | nome, `family`, `origin`, `type`, `cycle`, `watering`, `watering_general_benchmark`, `sunlight`, `care_level`, `dimensions`, `poisonous_to_*`, `description`, `default_image` |
| Plantas similares | `species-list?q={gênero}` | o mesmo da busca (o gênero é a 1ª palavra do nome científico) |

## Como as respostas são lidas (tolerância)

O JSON do Perenual é irregular. Por isso:
- `Json { ignoreUnknownKeys; isLenient; coerceInputValues; explicitNulls = false }`.
- Só o `id` é obrigatório; o resto é opcional. Campos que mudam de tipo (`scientific_name`, `sunlight`, `origin`, `default_image`, …) são lidos como `JsonElement` por funções tolerantes (`PerenualMapper.kt`).
- O **plano gratuito** troca alguns valores por avisos ("Upgrade Plans To Premium/Supreme …") e imagens por `upgrade_access.jpg`.
  O app trata esses valores como **ausentes** (a linha não aparece / a planta usa o placeholder).
- Um item sem nome utilizável é descartado da lista em vez de quebrar tudo.

## Do JSON ao domínio (`PerenualMapper.kt`)

| API (inglês) | App (português) |
|---|---|
| `sunlight`: full sun / part shade / filtered shade … | Sol pleno / Meia sombra / Sombra filtrada … |
| `watering`: Frequent / Average / Minimum / None | Frequente / Média / Mínima / Quase nenhuma |
| `type`: tree / shrub / vine / fern / palm … | Árvore / Arbusto / Trepadeira / Samambaia / Palmeira … |
| `cycle`: Perennial / Annual / Biennial | Perene / Anual / Bienal |
| `care_level`: Low / Medium / High | Fácil / Moderada / Difícil |
| `dimensions` (feet) | Porte em cm/m (ex.: "30 cm a 1,5 m") |
| `poisonous_to_pets/humans` | "Tóxica para pessoas e pets" / "Não tóxica" |

**Intervalo de rega:** usa `watering_general_benchmark` (ex.: `5-7 days` → média de 6 dias) quando existe; senão a categoria
(Frequent = 3 dias, Average = 7, Minimum = 14, None = 30); senão 7 dias. **Adubação:** a API não informa; padrão de 30 dias.
A **descrição** continua em inglês (a interface avisa isso).

## Limites do plano gratuito e como o app economiza

O plano gratuito limita as requisições por dia. Medidas:
1. A busca só dispara **ao confirmar** (botão ou tecla "buscar"), não a cada letra.
2. Cache de buscas em memória (10 min) e de detalhes em disco (7 dias).
3. As **plantas similares** só são buscadas quando o usuário abre a aba "Sobre a planta".
4. Ao adicionar da lista de resultados, o app tenta buscar os detalhes; se falhar, adiciona com os dados do resultado.

## Erros e o que o usuário vê

| Situação | `ErroPlantas` | Mensagem | Tentar de novo? |
|---|---|---|---|
| Sem `PERENUAL_API_KEY` | `ChaveNaoConfigurada` | explica como configurar | não |
| HTTP 401/403 | `ChaveInvalida` | chave recusada | não |
| HTTP 429 | `LimiteExcedido` | limite diário atingido | não |
| Sem internet / timeout | `SemConexao` | sem conexão | sim |
| HTTP 404 | `NaoEncontrado` | planta não encontrada | não |
| HTTP 5xx | `Servidor(código)` | serviço indisponível | sim |
| JSON inesperado | `RespostaInvalida` | resposta inesperada | sim |

## Segurança
A URL completa (com a chave) nunca é registrada em log nem incluída em mensagens de erro.
