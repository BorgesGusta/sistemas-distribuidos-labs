# Lab 01: Ad Server, Escalabilidade Horizontal e Cache Stampede

Simulação de um servidor de entrega de anúncios (Ad Server) consultando 100.000 campanhas ativas sob concorrência (150 VUs no k6) para observar onde o gargalo acontece e como mitigar o efeito manada (Cache Stampede) na expiração de chaves.

## Arquitetura

    [k6 (150 VUs)] ---> [Nginx LB :8080] ---> [ad-server (1..3x Spring Boot)]
                                                     |             |
                                                     v             v
                                               [Redis :6379]  [Postgres :5432 (0.5 vCPU)]

## Como reproduzir

1. Subir ambiente base (1 instância, sem cache):
   docker compose up -d --build && k6 run scripts/load-test.js

2. Escalar aplicação para 3 réplicas atrás do Nginx (sem cache):
   docker compose up -d --scale ad-server=3 && k6 run scripts/load-test.js

3. Ativar Redis sem proteção contra expiração simultânea:
   printf "APP_CACHE_ENABLED=true\nAPP_CACHE_LOCK_ENABLED=false\n" > .env
   docker compose up -d --scale ad-server=3 --force-recreate && k6 run scripts/load-test.js

4. Ativar trava distribuída (SETNX) na recomputação do cache:
   printf "APP_CACHE_ENABLED=true\nAPP_CACHE_LOCK_ENABLED=true\n" > .env
   docker compose up -d --scale ad-server=3 --force-recreate && k6 run scripts/load-test.js

## Resultados Coletados (MacBook Air Apple Silicon, Docker 8GB RAM, Postgres 0.5 vCPU)

| Cenário | Vazão (RPS) | Latência Média | p(95) | Latência Máxima |
| :--- | :--- | :--- | :--- | :--- |
| 1 instância (sem cache) | 22.26 req/s | 3.92s | 7.20s | 12.20s |
| 3 instâncias + Nginx (sem cache) | 23.04 req/s | 3.80s | 7.99s | 12.48s |
| 3 instâncias + Redis (sem lock) | 5,314 req/s | 16.50ms | 14.36ms | 10.10s |
| 3 instâncias + Redis + Lock | 8,696 req/s | 9.52ms | 16.80ms | 308.41ms |

## Observações Práticas

- Escalar stateless não resolve gargalo stateful: triplicar as réplicas do Spring Boot mantendo leitura direta no Postgres manteve a vazão estagnada em ~23 req/s. O ponto de contenção era a CPU do banco executando ORDER BY bid_amount DESC, RANDOM() sobre 100k linhas.
- Cache Stampede na prática: com o Redis ativo e TTL curto (5s), a média caiu para 16.5ms, mas o max continuou batendo 10.1s porque todas as requisições simultâneas atingiam o Postgres no instante em que a chave expirava.
- Mitigação com Lock: usar setIfAbsent (SET NX) no Redis fez apenas uma thread consultar o banco enquanto as demais aguardavam 60ms para ler o cache atualizado, reduzindo a latência máxima de 10.1s para 308.41ms.
- Nota de infraestrutura: no primeiro boot, o Spring Boot falhou antes do Postgres terminar o init.sql (100k inserts), pois depends_on no Docker Compose aguarda o container subir, não o banco aceitar conexões.
