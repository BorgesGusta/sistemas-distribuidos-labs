# Sistemas Distribuídos Labs

Laboratórios práticos de sistemas distribuídos baseados na web. O objetivo deste repositório não é apenas implementar APIs funcionais, mas provocar gargalos reais sob carga, injetar falhas de rede e medir o comportamento do sistema antes e depois de cada solução arquitetural.

Cada diretório é um experimento isolado com infraestrutura própria via Docker Compose e testes de carga automatizados com k6.

## Roteiro de Experimentos

| Nível | Experimento | Contexto Real | Conceitos Testados | Status |
| :--- | :--- | :--- | :--- | :--- |
| 01 | [Ad Server](./lab-01-ad-server) | Entrega de anúncios sob alta leitura | Load Balancing (Nginx), gargalo stateful no Postgres, Cache-Aside (Redis) e mitigação de Cache Stampede com trava distribuída (SET NX). | Concluído |
| 02 | [Payment Gateway](./lab-02-payment-gateway) | Checkout e serviço antifraude | Falhas em cascata, injeção de latência (Toxiproxy), Circuit Breaker, Fallback e Chaves de Idempotência. | Concluído |
| 03 | [Click Analytics](./lab-03-click-analytics) | Contabilização de cliques e views | Ingestão assíncrona com Kafka/RabbitMQ, processamento em lote (batching) e consistência eventual. | Concluído |
| 04 | [Ticket Booking](./lab-04-ticket-booking) | Venda de ingressos concorrente | Condições de corrida distribuídas (overselling) e bloqueios distribuídos (Distributed Locks). | Concluído |

## Como executar os laboratórios

### Pré-requisitos
- Docker e Docker Compose (v2+)
- k6 (para execução dos testes de estresse)

### Passo a passo geral
1. Clone o repositório:
   git clone https://github.com/BorgesGusta/sistemas-distribuidos-labs.git
   cd sistemas-distribuidos-labs
2. Entre na pasta do experimento desejado (ex: `cd lab-01-ad-server`) e siga o roteiro descrito no `README.md` interno.
