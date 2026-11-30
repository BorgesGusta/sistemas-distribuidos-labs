# Lab 03: Contabilização de Cliques, Mensageria e Consistência Eventual

Simulação de um pipeline de ingestão de cliques em alta escala (150 VUs) usando RabbitMQ e processamento em lote (batching) no consumidor para desacoplar a escrita do PostgreSQL e garantir tolerância a falhas do worker.

## Arquitetura

    [k6 (150 VUs)] ---> [click-api :8080] ---> [RabbitMQ (clicks.queue)] ---> [analytics-worker (batch 1s)] ---> [Postgres :5432]

## Como reproduzir

1. Subir ambiente com modo assíncrono:
   printf "APP_ASYNC_MODE=true\n" > .env
   docker compose up -d --build

2. Teste de ingestão sob carga (150 VUs):
   k6 run scripts/load-test.js

3. Simular queda do consumidor e observar consistência eventual:
   docker compose stop analytics-worker
   k6 run --duration 5s --vus 50 scripts/load-test.js
   curl http://localhost:8080/stats
   docker compose start analytics-worker && sleep 5 && curl http://localhost:8080/stats

## Resultados Coletados (MacBook Air Apple Silicon)

| Teste | Vazão (RPS) | Latência Média | p(95) | Erros |
| :--- | :--- | :--- | :--- | :--- |
| Ingestão assíncrona (150 VUs) | 13,852 req/s | 5.73ms | 21.72ms | 0.00% |
| Worker offline (50 VUs por 5s) | 15,100 req/s | 3.27ms | 8.37ms | 0.00% |

### Prova de Consistência Eventual (Campanha 1)
- Antes de parar o worker: 225.984 cliques
- Durante a queda (75.584 eventos enviados): 225.984 cliques no Postgres (eventos retidos na fila)
- 5s após religar o worker: 241.128 cliques (100% dos eventos drenados e consolidados em lote)
