# Decisões técnicas

Registro das escolhas feitas onde a especificação deixava margem ou exigia complemento.

## 1. Spring Boot 3.5 e Java 21

A especificação (seção 9) define Java 17/21 e Spring Boot 3.x. O esqueleto anterior usava Boot 4.1 e Java 25; o projeto foi alinhado à especificação. Spring Cloud 2025.0 (compatível com Boot 3.5) é usado no gateway.

## 2. LLM com fallback determinístico

O LangChain4j é usado com um provedor compatível com a API da OpenAI (`LLM_BASE_URL`), o que também cobre Gemini, Azure e modelos locais via endpoint compatível. Sem chave (`LLM_ENABLED=false`) ou em caso de falha, entra o **extrator por regras**. Assim o sistema funciona sem custo de LLM e continua respondendo se o provedor cair.

## 3. Nenhuma inferência de especialidade a partir de sintomas

A seção 8 proíbe triagem clínica. Por isso, a especialidade só é extraída quando o usuário a **nomeia** ("cardiologista"). Um pedido como "tenho palpitações, o que faço?" retorna `NEEDS_CLARIFICATION`. O prompt do LLM proíbe explicitamente esse mapeamento.

> Observação: a branch `Feature-Langchain4j` tinha um prompt de triagem (sintoma → especialidade). Ele **não** foi incorporado, porque contraria a seção 8.

## 4. Emergência detectada antes do LLM

O detector de emergência é determinístico e roda antes de qualquer chamada ao LLM, para que a orientação ao SAMU nunca dependa da disponibilidade ou do julgamento do modelo. O LLM também pode sinalizar emergência; qualquer um dos dois sinais interrompe o fluxo.

## 5. Resposta final redigida a partir do ranking

Por padrão, a resposta usa um template no formato do exemplo da seção 1.3. Com o LLM habilitado, ele redige o texto recebendo **somente** os dados do ranking; se a resposta não citar a recomendação de rank 1, é descartada.

## 6. Normalização do score

A especificação define os pesos, mas não a normalização. Ver a tabela em [arquitetura.md](arquitetura.md#ranking). "Relevância" foi modelada como popularidade relativa (quantidade de avaliações em escala logarítmica), e "Especialidade" como correspondência confirmada (1), sugerida pela busca textual (0.5) ou ausente (0).

## 7. Interpretação de "até 2 tentativas"

Implementado como 1 chamada original mais até 2 novas tentativas (`max-attempts: 3`), apenas para falhas transitórias. Para ter só 2 chamadas no total, basta ajustar `resilience4j.retry.instances.googlePlaces.max-attempts` para 2.

## 8. Fornecedor de mapas fictício

`MAPS_PROVIDER=mock` gera estabelecimentos fictícios ao redor da localização informada. Ele existe para desenvolvimento e demonstrações sem chave da Google e **não deve ser usado em produção**: o serviço registra um aviso ao subir com ele.

## 9. Complementos ao modelo de dados

- `users.password_hash` (V2): necessário para a autenticação JWT exigida na seção 5.3.
- Índice único em `preferences.user_id` (V3): uma linha de preferências por usuário.
- Índice em `recommendation_history (user_id, created_at)` (V4): consulta do histórico.

As tabelas da seção 4.3 foram criadas exatamente como especificadas; os complementos ficam em instruções separadas.

## 10. Rate limiting em memória

O rate limit usa um token bucket em memória por instância do gateway. Com várias instâncias, o limite vale por instância; para um limite global, troque por um backend compartilhado (ex.: Redis), mantendo a mesma interface do filtro.

## 11. Histórico de buscas e privacidade

O texto original do pedido é armazenado (`raw_query`, exigido pela seção 4.3) e pode conter dados de saúde. Recomendações para produção, alinhadas à LGPD: política de retenção (ex.: expurgo após N meses), acesso restrito ao banco e um endpoint para o titular apagar o próprio histórico.

## 12. Ponto em aberto na especificação

A seção 2.3 menciona `GET /api/v1/FOFA?psicólogo`, sem descrição. O endpoint não foi implementado. Se a intenção for uma busca via GET (ex.: `GET /api/v1/recommendations?q=psicólogo&lat=..&lng=..`), ela pode ser adicionada sobre o mesmo caso de uso.
