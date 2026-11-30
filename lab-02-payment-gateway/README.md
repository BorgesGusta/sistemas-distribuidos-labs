# Lab 02: Gateway de Pagamentos, Circuit Breaker e Idempotência

Simulação de um serviço de checkout que consulta um serviço externo de antifraude através de um proxy de falhas (Toxiproxy), demonstrando como latência de rede esgota threads e como mitigar falhas em cascata e cobranças duplicadas.

## Arquitetura

    [k6 (60 VUs)] ---> [checkout-service :8080 (20 threads)] ---> [Toxiproxy :9090] ---> [antifraud-service :8081]
                                   |
                                   v
                             [Redis :6379 (Idempotency-Key)]

## Como reproduzir

1. Subir ambiente e configurar rota no Toxiproxy:
   docker compose up -d --build
   curl -X POST http://localhost:8474/proxies -d '{"name":"antifraud","listen":"0.0.0.0:9090","upstream":"antifraud-service:8081"}'

2. Cenário 1 - Rede saudável (50ms):
   k6 run scripts/load-test.js

3. Cenário 2 - Injetar 3s de atraso sem proteção:
   curl -X POST http://localhost:8474/proxies/antifraud/toxics -d '{"name":"slow_net","type":"latency","attributes":{"latency":3000}}'
   k6 run scripts/load-test.js

4. Cenário 3 - Ativar Circuit Breaker e Fallback sob atraso de 3s:
   printf "APP_CIRCUIT_BREAKER_ENABLED=true\n" > .env
   docker compose up -d --force-recreate checkout-service && k6 run scripts/load-test.js

## Resultados Coletados (MacBook Air Apple Silicon, Tomcat max 20 threads)

| Cenário | Vazão (RPS) | Latência Média | p(95) | Latência Máxima |
| :--- | :--- | :--- | :--- | :--- |
| Rede saudável (50ms) | 322.54 req/s | 111.23ms | 170.38ms | 197.87ms |
| Rede lenta (3s) sem proteção | 5.91 req/s | 6.25s | 9.11s | 9.18s |
| Rede lenta (3s) + Circuit Breaker | 27,663 req/s | 1.26ms | 2.09ms | 529.82ms |

## Observações Práticas

- Esgotamento de threads: com apenas 20 threads no Tomcat e 60 usuários simultâneos, um atraso de 3 segundos no serviço externo derrubou a vazão de 322 req/s para 5.9 req/s.
- Abertura rápida do circuito: com timeout de 400ms, apenas as 5 primeiras requisições sofreram atraso (max 529ms). Após o circuito abrir, compras de baixo valor passaram a ser aprovadas via fallback em ~1.2ms.
- Idempotência: o uso do header Idempotency-Key salvo no Redis garantiu o retorno do mesmo txId em chamadas repetidas sem duplicar o processamento.
