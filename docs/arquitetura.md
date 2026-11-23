# Arquitetura

## Fluxo ponta a ponta (Especificação, seção 3)

```mermaid
sequenceDiagram
    participant F as Frontend
    participant G as API Gateway
    participant AI as AI Service
    participant U as User Service
    participant R as Recommendation Service
    participant M as Maps Service
    participant GP as Google Places

    F->>G: POST /api/v1/recommendations (Bearer JWT)
    G->>G: valida JWT, rate limit, X-Request-Id
    G->>AI: encaminha com X-User-Id
    AI->>U: preferências (raio padrão) — melhor esforço
    AI->>AI: detector de emergência (antes do LLM)
    AI->>AI: LangChain4j extrai type/specialty/radius
    AI->>R: POST /api/v1/rankings (intenção estruturada)
    R->>M: Nearby Search ou Text Search
    M->>M: cache (hit?) 
    M->>GP: places:searchNearby / searchText (retry + circuit breaker, 2s)
    GP-->>M: estabelecimentos
    M-->>R: dados brutos
    R->>R: distância, filtros, score, ordenação
    R-->>AI: ranking
    AI->>AI: resposta em linguagem natural
    AI-)U: histórico (assíncrono)
    AI-->>G: resposta
    G-->>F: resposta final
```

## Responsabilidades

| Decisão | Quem decide |
| :--- | :--- |
| O que o usuário quer (tipo, especialidade, raio explícito) | AI Service (LLM, com fallback por regras) |
| Se é emergência | AI Service: detector determinístico **antes** do LLM, mais o sinal do LLM |
| Quais locais existem | Maps Service (Google Places) |
| Distância, filtros e ordem | Recommendation Service (determinístico) |
| Texto da resposta | AI Service: template determinístico ou LLM restrito aos dados do ranking |

A IA nunca altera a ordem nem os valores do ranking. Se o texto do LLM não citar a recomendação de rank 1, ele é descartado e o template é usado.

## Clean Architecture (seção 4.2)

Cada serviço segue a mesma organização:

```
com.smarthealth.<serviço>/
├── domain/          entidades, value objects e regras puras (sem Spring)
├── application/     casos de uso, DTOs e portas (interfaces)
├── infrastructure/  adaptadores: clientes HTTP, JPA, cache, configuração
└── interfaces/rest  controllers e tratamento de erros (ProblemDetail, RFC 7807)
```

As portas (`PlacesProvider`, `PlacesGateway`, `RankingGateway`, `UserRepository`...) isolam os fornecedores. Trocar a Google por Mapbox/OSM exige apenas uma nova implementação de `PlacesProvider` no Maps Service.

## Ranking

| Componente | Normalização | Peso |
| :--- | :--- | :---: |
| Distância | `1 − distância / raio` (Haversine) | 0.40 |
| Avaliação | `nota / 5` (sem nota = 0) | 0.30 |
| Relevância | `log(1 + nº avaliações) / log(1 + maior nº do conjunto)` | 0.20 |
| Especialidade | 1 se nome/tipo confirma; 0.5 se veio da busca textual pela especialidade; 0 caso contrário | 0.10 |

- Pesos configuráveis em `recommendation.weights.*`; se não somarem 1.0, o serviço não sobe.
- Filtros: fora do raio, `CLOSED_PERMANENTLY`, sem localização, duplicados e nota mínima opcional (`recommendation.min-rating`).
- Desempate: menor distância.
- A resposta expõe `scoreBreakdown` e `weights`, o que torna o ranking auditável.

## Resiliência e performance (seção 5)

| Mecanismo | Onde | Configuração |
| :--- | :--- | :--- |
| Timeout | Maps → Google | 2s por chamada |
| Retry | Maps → Google | até 2 novas tentativas, backoff exponencial, só em falhas transitórias (timeout, rede, 5xx, 429) |
| Circuit Breaker | Maps → Google, Recommendation → Maps, AI → Recommendation | janela de 20 chamadas, abre com 50% de falhas |
| Cache | Maps Service | chave `hospital:{lat}:{lng}:{raio}` (3 casas decimais), TTL 10 min, Caffeine ou Redis |
| Fallback | Maps Service | última resposta conhecida (TTL 24h) marcada `stale=true`; sem dados, 503 com mensagem amigável |
| Melhor esforço | AI → User Service | preferências e histórico nunca bloqueiam a recomendação |

## Segurança (seção 5.3)

- O gateway valida o JWT HS256 (assinatura, expiração e issuer) emitido pelo User Service.
- O gateway injeta `X-User-Id` a partir do `sub` do token e descarta qualquer valor enviado pelo cliente.
- Os serviços internos não são expostos: no Compose, só o gateway publica porta. Endpoints `/api/v1/rankings`, `/api/v1/places` e `/internal/**` não têm rota no gateway.
- Senhas com BCrypt. O login responde da mesma forma, e no mesmo tempo, para e-mail inexistente e para senha errada.
- Rate limit por usuário autenticado ou por IP, com resposta 429 e `Retry-After`.
- Segredos apenas por variáveis de ambiente; o `.env` é ignorado pelo Git.

## Observabilidade (seção 5.4)

Todos os serviços expõem `/actuator/health` (com probes de liveness e readiness) e `/actuator/prometheus`.

| Métrica | Serviço |
| :--- | :--- |
| `request_count`, `request_latency`, `error_count` | api-gateway |
| `google_api_latency` | maps-service |
| `ai_latency` | ai-service (extração de intenção e redação da resposta) |
| `cache_hit`, `cache_miss` | maps-service |

O gateway gera ou propaga `X-Request-Id` e registra uma linha de log de acesso por requisição.

## Banco de dados (seção 4.3)

Migrations Flyway em `user-service/src/main/resources/db/migration`:

| Versão | Conteúdo |
| :--- | :--- |
| V1 | `users`, exatamente como na especificação |
| V2 | `users.password_hash`, necessária para a autenticação JWT |
| V3 | `preferences`, como na especificação, mais índice único por usuário |
| V4 | `recommendation_history`, como na especificação, mais índice `(user_id, created_at)` |

O Hibernate roda com `ddl-auto=validate`: o schema é responsabilidade exclusiva do Flyway.
