# Lab 04: Venda de Ingressos Concorrente e Bloqueios Distribuídos

Simulação de abertura de vendas (Flash Sale) com 10 ingressos disponíveis e 200 requisições simultâneas (100 VUs) distribuídas entre 3 instâncias da API, demonstrando o problema de venda duplicada (overselling) e a solução com trava distribuída no Redis.

## Arquitetura

    [k6 (100 VUs / 200 reqs)] ---> [Nginx LB :8080] ---> [ticket-service (3x Spring Boot)]
                                                                  |              |
                                                                  v              v
                                                            [Redis :6379]  [Postgres :5432]

## Como reproduzir

1. Subir 3 instâncias sem proteção contra concorrência:
   docker compose up -d --build --scale ticket-service=3
   k6 run scripts/load-test.js
   curl http://localhost:8080/events/1

2. Resetar estoque para 10 ingressos e ativar Distributed Lock no Redis:
   printf "APP_LOCK_ENABLED=true\n" > .env
   docker compose up -d --scale ticket-service=3 --force-recreate
   curl -X POST http://localhost:8080/events/1/reset
   k6 run scripts/load-test.js
   curl http://localhost:8080/events/1

## Resultados Coletados (Estoque inicial: 10 ingressos | Carga: 200 tentativas)

| Cenário | Ingressos Vendidos (200 OK) | Bloqueados (409 Sold Out) | Estoque Final no Banco | Latência Média |
| :--- | :--- | :--- | :--- | :--- |
| Sem trava distribuída | 200 (Overselling!) | 0 | 1 (Inconsistente) | 225.52ms |
| Com Distributed Lock (Redis) | 10 (Exato) | 190 | 0 (Consistente) | 633.37ms |

## Observações Práticas

- Condição de corrida (Lost Update): sem trava, dezenas de requisições leram available_tickets = 10 ao mesmo tempo entre as 3 instâncias antes que o UPDATE fosse concluído, vendendo 200 ingressos onde só existiam 10.
- Trade-off Consistência vs Latência: o uso do lock distribuído com SET NX e liberação atômica via script Lua garantiu 100% de integridade financeira, elevando a latência média de 225ms para 633ms devido à fila de espera pela trava (contenção).
