![Status](https://img.shields.io/badge/Status-MVP%20conclu%C3%ADdo-brightgreen)
![Architecture](https://img.shields.io/badge/Architecture-Microservices-orange)
![AI](https://img.shields.io/badge/AI-LangChain4j-yellow)
![Backend](https://img.shields.io/badge/Backend-Spring%20Boot%203.5-green)
![Java](https://img.shields.io/badge/Java-21-blue)

# DocMatch — Smart Health Recommendation

> Plataforma que recebe pedidos em linguagem natural ("Preciso de um cardiologista perto de mim"), identifica a intenção com IA (LangChain4j), consulta a Google Places API e aplica um **ranking determinístico** para recomendar hospitais e médicos.

**A IA só interpreta o pedido e redige a resposta.** Distância, filtros, ordenação e regras de negócio são calculados pelo backend. O sistema **não** faz diagnóstico, prescrição, triagem nem interpretação de exames. Em sinais de emergência, o fluxo é interrompido e o usuário é orientado a ligar para o **SAMU (192)**.

---

## Arquitetura

```mermaid
graph TD
    F[Frontend] -->|HTTPS + JWT| G[API Gateway<br/>JWT · Rate limit · CORS · Logs]
    G -->|/api/v1/recommendations| AI[AI Service<br/>LangChain4j]
    G -->|/api/v1/auth · /api/v1/users| U[User Service<br/>PostgreSQL + Flyway]
    AI -->|intenção estruturada| R[Recommendation Service<br/>Regras + Score]
    AI -.->|histórico / preferências| U
    R --> M[Maps Service<br/>Cache + Circuit Breaker]
    M --> GP[(Google Places API)]
    M -.-> RD[(Redis)]
    U --> PG[(PostgreSQL)]
```

| Serviço | Porta local | Responsabilidade |
| :--- | :---: | :--- |
| `api-gateway` | 8080 | Ponto único de entrada: roteamento, validação JWT, rate limiting, CORS, logs e métricas |
| `ai-service` | 8081 | Interpretação do texto (LangChain4j), detecção de emergência e redação da resposta |
| `recommendation-service` | 8082 | Distância (Haversine), filtros e fórmula de score |
| `maps-service` | 8083 | Abstração da Google Places API (Nearby, Text Search, Place Details), cache e resiliência |
| `user-service` | 8084 | Contas, login (emissão de JWT), preferências e histórico |

**Fórmula de ranking** (componentes normalizados entre 0 e 1; pesos configuráveis):

```
Score = Distância × 0.40 + Avaliação × 0.30 + Relevância × 0.20 + Especialidade × 0.10
```

Detalhes em [docs/arquitetura.md](docs/arquitetura.md), API em [docs/api.md](docs/api.md) e decisões técnicas em [docs/decisoes-tecnicas.md](docs/decisoes-tecnicas.md).

---

## Como rodar

### Com Docker Compose (ambiente completo)

```bash
cp .env.example .env
# Edite o .env: defina DATABASE_PASSWORD e JWT_SECRET (mínimo 32 caracteres).
# Sem chave da Google, mantenha MAPS_PROVIDER=mock (dados fictícios).
docker compose up --build
```

Somente o gateway é exposto, em `http://localhost:8080`.

```bash
# 1. Criar conta e obter token
curl -X POST localhost:8080/api/v1/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Maria","email":"maria@example.com","password":"senha-forte-123"}'
TOKEN=$(curl -s -X POST localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"maria@example.com","password":"senha-forte-123"}' | jq -r .accessToken)

# 2. Pedir uma recomendação
curl -X POST localhost:8080/api/v1/recommendations -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"query":"Quero um cardiologista perto de mim","latitude":-23.5505,"longitude":-46.6333}'
```

### Testes

```bash
./mvnw verify          # todos os serviços
./mvnw verify -pl ai-service
```

Os testes de migrations do PostgreSQL usam Testcontainers e rodam automaticamente quando há Docker disponível (no CI, sempre).

### Variáveis de ambiente

| Variável | Descrição |
| :--- | :--- |
| `GOOGLE_MAPS_API_KEY` | Chave da Google Places API (New) |
| `MAPS_PROVIDER` | `google` (padrão) ou `mock` (dados fictícios, sem chave) |
| `LLM_ENABLED`, `LLM_API_KEY`, `LLM_BASE_URL`, `LLM_MODEL` | LLM compatível com a API da OpenAI. Com `LLM_ENABLED=false`, usa o extrator determinístico |
| `DATABASE_PASSWORD` | Senha do PostgreSQL |
| `JWT_SECRET` | Segredo HMAC compartilhado entre gateway e user-service (≥ 32 caracteres) |
| `CORS_ALLOWED_ORIGINS` | Origens do frontend permitidas |
| `RATE_LIMIT_CAPACITY` | Requisições por cliente por minuto (padrão 60) |

Nenhuma chave é commitada: use o `.env` (ignorado pelo Git) ou os secrets do repositório.

---

## Roadmap do MVP (especificação técnica)

| Sprint | Épico | Status |
| :---: | :--- | :---: |
| 1 | Foundation & LangChain4j Setup | ✅ |
| 2 | Conversational AI & Intent Extraction | ✅ |
| 3 | Geolocalização & Google Maps Integration | ✅ |
| 4 | Hospital Recommendation Module | ✅ |
| 5 | Doctor Recommendation Module | ✅ |
| 6 | Recommendation Engine & Scoring | ✅ |
| 7 | Resilience & Performance (Cache/Circuit Breaker) | ✅ |
| 8 | Security & API Gateway Setup | ✅ |
| 9 | Database & History Persistence | ✅ |
| 10 | Production Deployment & MVP Fine-tuning | ✅ |

### Próximas fases (pós-MVP)

Ideias registradas na visão do produto, ainda sem especificação detalhada:

- Avisos de tempo desde a última consulta/exame
- Lembretes diários de medicamentos
- Home Care para enfermeiros
- Favoritos
- Rede de familiares/cuidadores com consentimento granular

---

## Fluxo de trabalho (GitFlow)

- `main`: código estável pronto para produção
- `develop`: integração das funcionalidades
- `feature/*`: uma branch por épico (ex.: `feature/foundation-langchain4j`)

O CI (GitHub Actions) compila, roda todos os testes, constrói as imagens Docker e valida o `docker-compose.yml` a cada push e pull request.

---

## Governança clínica

O Smart Health Recommendation é estritamente uma ferramenta de descoberta geográfica. **Não** realiza diagnósticos, prescrição de medicamentos, triagem ou decisões clínicas, interpretação de exames, nem substitui consultas médicas. Em situações de emergência, ligue **192 (SAMU)**.
