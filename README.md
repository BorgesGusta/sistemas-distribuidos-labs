# Sistemas Distribuídos Labs

Laboratórios práticos de sistemas distribuídos baseados na web. O objetivo deste repositório não é apenas implementar APIs funcionais, mas provocar gargalos reais sob carga, injetar falhas de rede e medir o comportamento do sistema antes e depois de cada solução arquitetural.

Cada diretório é um experimento isolado com infraestrutura própria via Docker Compose e testes de carga automatizados com k6.

## Roteiro de Experimentos

| Nível | Experimento | Contexto Real | Conceitos Testados | Status |
| :--- | :--- | :--- | :--- | :--- |
| 01 | [Ad Server](./lab-01-ad-server) | Entrega de anúncios sob alta leitura | Load Balancing (Nginx), gargalo stateful no Postgres, Cache-Aside (Redis) e mitigação de Cache Stampede com trava distribuída (SET NX). | Concluído |
| 02 | Payment Gateway | Checkout e serviço antifraude | Falhas em cascata, injeção de latência (Toxiproxy), Circuit Breaker, Fallback e Chaves de Idempotência. | Planejado |
| 03 | Click Analytics | Contabilização de cliques e views | Ingestão assíncrona com Kafka/RabbitMQ, processamento em lote (batching) e consistência eventual. | Planejado |
| 04 | Ticket Booking | Venda de ingressos concorrente | Condições de corrida distribuídas (overselling) e bloqueios distribuídos (Distributed Locks). | Planejado |

## Como executar os laboratórios

### Pré-requisitos
- Docker e Docker Compose (v2+)
- k6 (para execução dos testes de estresse)

### Passo a passo geral
1. Clone o repositório e entre na pasta do experimento desejado (ex: `cd lab-01-ad-server`).
2. Siga os comandos de subida e coleta de métricas descritos no `README.md` interno de cada laboratório.
