# SST Hub

[![CI](https://github.com/gabrielVrodriguez/sst-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/gabrielVrodriguez/sst-hub/actions/workflows/ci.yml)

Aplicação de saúde e segurança do trabalho (SST) que cobre o fluxo do exame ocupacional até o ASO:
cadastro de empresas e funcionários, agendamento de exames, busca do resultado em uma clínica
legada via **SOAP**, emissão do **ASO** e entrega de um evento ao eSocial S-2220 (simulado) por
meio de um **Transactional Outbox**, com retentativas e consumo idempotente.

O objetivo é mostrar uma stack corporativa legada (Java 8, Java EE 8, WildFly) com práticas
atuais: arquitetura hexagonal, integração WSDL-first, migrations versionadas, testes contra MySQL
real, Docker e CI. Usa somente dados sintéticos; não é um sistema médico.

[![Vídeo de visão geral do SST Hub (40 s)](docs/media/sst-hub-overview-poster.jpg)](docs/media/sst-hub-overview.mp4)

## Stack

| Camada | Escolha |
|---|---|
| Back-end | Java 8, Java EE 8 (`javax.*`): JAX-RS, JAX-WS, CDI, JPA/JTA, Bean Validation, EJB Timer |
| Servidor | WildFly 26.1.3 |
| Banco | MySQL 8.4 + Flyway |
| Testes (back) | JUnit 5, Mockito 4, Testcontainers |
| Front-end | React 19, TypeScript, Vite, Tailwind CSS, shadcn/ui |
| Testes (front) | Vitest + Testing Library |
| Runtime e CI | Docker Compose, GitHub Actions |

## Requisitos

- Docker com Docker Compose (suficiente para rodar).
- Para desenvolver: JDK 8 (o build usa o `./mvnw`) e Node.js 24.

## Como rodar

```sh
docker compose up --build                     # banco, migrations, WildFly e console
docker compose --profile seed run --rm seed   # opcional: dados sintéticos
```

- Console: <http://localhost:3000>. Sem o seed, o sistema começa vazio, e *Ver demonstração*
  (rodapé da barra lateral) mostra dados fictícios somente leitura.
- API: <http://localhost:8080/sst-hub-backend/api/health>
- Contrato SOAP da clínica: <http://localhost:8080/legacy-soap-provider/ClinicResultService?wsdl>

Testes:

```sh
./mvnw clean verify            # unitários + integração com MySQL (JDK 8 + Docker)
cd frontend && npm test        # console
scripts/smoke.sh               # stack em execução, de ponta a ponta
```

O [roteiro de demonstração](docs/demo.md) mostra o fluxo completo, incluindo as falhas simuladas.

## Endpoints

Base: `/sst-hub-backend/api`

```text
GET    /health
POST   /companies              GET /companies            GET|PUT /companies/{id}
POST   /employees              GET /employees            GET|PUT /employees/{id}
POST   /exams                  GET /exams                GET /exams/{id}
POST   /exams/{id}/performed | reschedule | cancel | request-result
PUT    /exams/{id}/clinic-reference
POST   /exams/{id}/aso         GET /asos                 GET /asos/{id}
GET    /outbox                 GET /outbox/summary       POST /outbox/{eventId}/retry
GET    /outbox/target          PUT /outbox/target
```

As ações de exame enviam a `version` carregada (concorrência otimista). Os erros seguem o corpo
`{code, message, fieldErrors}`.

## Decisões técnicas

- **Monólito modular com arquitetura hexagonal:** domínio sem dependência de framework; SOAP,
  JPA e REST ficam nos adaptadores.
- **Transactional Outbox:** o ASO e o evento são gravados na mesma transação; um timer EJB entrega
  depois (`SKIP LOCKED`, 5 tentativas com backoff, `FAILED` com reprocessamento manual). O receptor
  deduplica pelo id do evento.
- **Chamada SOAP fora de transação:** nenhuma conexão fica presa esperando a clínica; falhas viram
  422, 503 ou 502.
- **Regras garantidas no banco:** um exame em aberto por tipo e um ASO por exame, via índices
  únicos; Flyway é o dono do schema.
- **Concorrência otimista** (`@Version`) nas ações sobre o exame.

As decisões estão registradas em [ADRs](docs/adr/) (ADR-001 a ADR-010), com contexto e trade-offs.
