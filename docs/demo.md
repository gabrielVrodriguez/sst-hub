# Demo script

A reproducible walkthrough of SST Hub (about 7 minutes) using the synthetic seed data. Every step
names what to click and what to observe. The console is in Brazilian Portuguese; labels are
quoted as they appear.

## Prepare (before the demo)

From a clean clone, with Docker running:

```sh
docker compose up --build -d                    # wait until the console answers on :3000
docker compose --profile seed run --rm seed     # synthetic data through the API
```

To start over at any time (this removes the data volume):

```sh
docker compose down -v && docker compose up -d && docker compose --profile seed run --rm seed
```

Seeded data used below:

| Employee | Exam | State after the seed |
|---|---|---|
| Beatriz Nogueira Lima | Periódico, clinic reference `SIM-SEED05-FIT` | Agendado |
| Juliana Martins Rocha | Retorno ao trabalho, `SIM-SEED04-PENDING` | Aguardando resultado (clinic says "pending") |
| Lucas Barbosa Teixeira | Mudança de risco ocupacional | Concluído, Apto, **no ASO yet** |
| Mariana, Rafael, Carlos | Admissional / Periódico | Concluído with ASO (Apto, Inapto, Apto) |

## 1. Overview (30 s)

Open <http://localhost:3000>. "Visão geral" shows live counts: registry, exams by status, ASOs by
conclusion and integration events by status. Every counter links to its filtered list.

*Point out:* statuses always carry text and an icon; the console works from 375 px wide.

## 2. Exam and clinic integration over SOAP (2 min)

1. "Exames", then the "Agendado" exam of **Beatriz Nogueira Lima**, then **"Registrar realização"**
   and confirm. The status becomes "Aguardando resultado", and the history records the transition.
2. **Slow clinic:** change "Protocolo da clínica" to `SIM-DEMO01-SLOW`, press "Salvar", then
   **"Buscar resultado na clínica"**.
   - After about 2 s: "A clínica não respondeu" (HTTP 503).
   - The exam is unchanged.
   - "Consultas à clínica" lists the attempt as "Clínica indisponível" with its duration.
3. Change the protocol back to `SIM-SEED05-FIT`, save, and fetch again.
   - "Resultado recebido: Apto. Exame concluído."
   - The "Resultado" panel shows the conclusion, result time and professional identifier.

*Point out:*
- The SOAP call runs outside any database transaction, and the result is recorded in its own transaction that re-checks the exam version.
- Failures never change the exam.
- Other references: `SIM-<id>-UNFIT`, `-PENDING`, `-INVALID` (HTTP 502); an unknown reference gives HTTP 422.

## 3. ASO and Transactional Outbox (1 min)

1. On the completed exam, press **"Emitir ASO"** and confirm. The ASO page opens:
   - Empregador, Trabalhador, Exame and Conclusão, a snapshot taken at issuance;
   - "Integração" with the event "ASO emitido".
2. Watch the event go from "Pendente" to "Processado" within about 2 s, without reloading.
3. Go back to the exam: it now links "Ver ASO", and "Emitir ASO" is no longer offered (one ASO per exam).

*Point out:* the ASO and its event are written in one JTA transaction; the dispatcher (an EJB timer) delivers the event afterwards. Two simultaneous issuances end with one 201 and one 409.

## 4. Retries, terminal failure and manual retry (2 min)

1. "Integração", then set "Modo de simulação" to **"Indisponível"**.
2. "Exames", then **Lucas Barbosa Teixeira**'s completed exam, then "Emitir ASO".
3. On the ASO page, the event stays "Pendente" with a growing "Tentativas" count, "Próxima tentativa"
   and the last error "Destino indisponível (simulado)." (backoff 2, 4, 8, 16 s).
4. "Integração", then the "Falhou" counter. After the 5th attempt (about 40 s), the event is listed as
   "Falhou" with "Tentativas esgotadas".
5. Set the mode back to **"Normal"**, press **"Reprocessar"** on the event and confirm. Within about 2 s it
   is "Processado".

*Point out:*
- Claims use `SELECT … FOR UPDATE SKIP LOCKED` with a lease, so several nodes can dispatch safely.
- Outcomes are fenced by the attempt number.
- `FAILED` is never discarded.

## 5. Idempotent consumer: lost acknowledgement (1 min)

1. "Integração", then set the mode to **"Confirmação perdida"**. Note the "Duplicatas ignoradas" counter.
2. "Exames", then **Juliana Martins Rocha**'s exam (Aguardando resultado). Change the protocol to
   `SIM-DEMO02-FIT`, fetch the result (Apto), then "Emitir ASO".
3. The event ends "Processado" with **2 attempts**, and on "Integração" "Duplicatas ignoradas" grew by one:
   - the first delivery was applied, but its acknowledgement was "lost";
   - the retry was recognized by its event id and not applied again.
4. Set the mode back to "Normal".

*Point out:* delivery is at-least-once; exactly-once effects come from deduplicating by event id.

## 6. Where to look in the code (optional)

| Topic | File |
|---|---|
| Exam state machine | `backend/src/main/java/com/ssthub/domain/exam/OccupationalExam.java` |
| Clinic orchestration (no transaction across the call) | `backend/src/main/java/com/ssthub/application/exam/ExamResultService.java` |
| Anti-corruption layer (SOAP) | `backend/src/main/java/com/ssthub/adapters/outbound/soap/SoapClinicResultGateway.java` |
| ASO issuance + outbox (one transaction) | `backend/src/main/java/com/ssthub/application/aso/AsoService.java` |
| Dispatcher and retry policy | `backend/src/main/java/com/ssthub/application/outbox/OutboxDispatcher.java`, `RetryPolicy.java` |
| `SKIP LOCKED` claim and fencing | `backend/src/main/java/com/ssthub/adapters/outbound/persistence/JpaOutboxDispatchStore.java` |
| Idempotent receiver | `backend/src/main/java/com/ssthub/adapters/outbound/integration/SimulatedS2220Receiver.java` |
| Concurrency proofs on MySQL | `backend/src/test/java/com/ssthub/adapters/outbound/persistence/OutboxDispatchIT.java`, `AsoPersistenceIT.java` |

## Verify instead of watching

`scripts/smoke.sh` (or `scripts\smoke.ps1`) runs the same flows against the API and is safe to
rerun on a seeded stack.
