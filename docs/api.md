# API

Todas as chamadas externas passam pelo API Gateway (`http://localhost:8080`). Os erros seguem o formato ProblemDetail (RFC 7807). Cada serviço publica o OpenAPI em `/swagger-ui.html` e `/v3/api-docs`, acessíveis apenas na rede interna.

## Públicas

### `POST /api/v1/auth/register`

```json
{ "name": "Maria Silva", "email": "maria@example.com", "password": "senha-forte-123" }
```

`201` → `{ "id", "name", "email", "createdAt" }` · `409` e-mail já cadastrado · `400` validação

### `POST /api/v1/auth/login`

```json
{ "email": "maria@example.com", "password": "senha-forte-123" }
```

`200` → `{ "accessToken": "...", "tokenType": "Bearer", "expiresIn": 3600 }` · `401` credenciais inválidas

## Autenticadas (`Authorization: Bearer <token>`)

### `POST /api/v1/recommendations`

```json
{ "query": "Quero um cardiologista perto de mim", "latitude": -23.5505, "longitude": -46.6333, "radiusMeters": 5000 }
```

- `latitude` e `longitude` são a localização atual do usuário ("perto de mim").
- `radiusMeters` é opcional, entre 100 e 50000. Prioridade: raio citado no texto > campo `radiusMeters` > preferência do usuário > 5000.

Resposta `200`:

```json
{
  "status": "SEARCH",
  "message": "A Clínica X é a opção mais próxima, a aproximadamente 0,6 km da localização informada, com avaliação de 4,6.",
  "intent": { "status": "SEARCH", "type": "DOCTOR", "specialty": "CARDIOLOGY",
              "latitude": -23.5505, "longitude": -46.6333, "radiusMeters": 5000 },
  "recommendations": [
    { "rank": 1, "id": "...", "name": "Clínica X", "address": "...", "latitude": -23.55, "longitude": -46.63,
      "distanceMeters": 582, "rating": 4.6, "userRatingCount": 180, "openNow": true,
      "phoneNumber": null, "mapsUri": "...", "score": 0.898 }
  ],
  "totalFound": 2,
  "disclaimer": "O Smart Health Recommendation é uma ferramenta de descoberta geográfica..."
}
```

| `status` | Significado |
| :--- | :--- |
| `SEARCH` | Recomendação calculada (a lista pode vir vazia se não houver locais no raio) |
| `EMERGENCY` | Risco de vida detectado: orientação para ligar 192; nenhuma busca é feita |
| `NEEDS_CLARIFICATION` | Não foi possível identificar hospital ou especialidade |

`503` quando a busca de locais está temporariamente indisponível.

### `POST /api/v1/recommendations/intent`

Mesmo corpo do endpoint anterior. Devolve apenas a intenção estruturada, sem executar a busca. Útil para depurar prompts.

### `GET /api/v1/users/me`

Perfil do usuário autenticado.

### `GET /api/v1/users/me/preferences` · `PUT /api/v1/users/me/preferences`

```json
{ "favoriteSpecialty": "CARDIOLOGY", "searchRadiusMeters": 3000 }
```

### `GET /api/v1/users/me/history?page=0&size=20`

Histórico de recomendações, do mais recente para o mais antigo.

## Especialidades suportadas

`CARDIOLOGY, PEDIATRICS, DERMATOLOGY, ORTHOPEDICS, GYNECOLOGY, OBSTETRICS, NEUROLOGY, OPHTHALMOLOGY, OTOLARYNGOLOGY, PSYCHIATRY, PSYCHOLOGY, ENDOCRINOLOGY, GASTROENTEROLOGY, UROLOGY, ONCOLOGY, PULMONOLOGY, NEPHROLOGY, RHEUMATOLOGY, GERIATRICS, GENERAL_PRACTICE, DENTISTRY, NUTRITION`

## Internas (rede interna, sem rota no gateway)

| Serviço | Endpoint |
| :--- | :--- |
| recommendation-service | `POST /api/v1/rankings` |
| maps-service | `GET /api/v1/places/nearby`, `GET /api/v1/places/search`, `GET /api/v1/places/{placeId}` |
| user-service | `POST /internal/v1/history`, `GET /internal/v1/users/{id}/preferences` |
