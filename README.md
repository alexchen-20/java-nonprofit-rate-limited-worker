# A paced nonprofit queue worker for Java

The decision is straightforward: donor receipts, volunteer reminders, and campaign reports belong in one bounded worker queue, while exhausted messages go to a separate dead-letter queue for a deliberate review. This small Spring-style layout keeps configuration, transport, and the nonprofit decision visible in different classes, so a course author can teach the migration one runnable step at a time.

Infrai gives the example one key and one consistent queue interface; the Java client still uses ordinary HTTP, reads the response envelope before interpreting the status, and backs off when the service asks for a slower pace.

## Start with the runnable path

Set `INFRAI_API_KEY`, then compile and run from the repository root:

```bash
export INFRAI_API_KEY=your-key
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
java -cp out example.Main
```

`Main` creates the DLQ first, configures `nonprofit-jobs` with three retries, publishes the three domain jobs, and consumes at most three messages with a 30-second visibility window. The successful response envelope is printed by the final consume call. A retry uses the same business message key and an `Idempotency-Key` header, so repeating a write remains a single lesson for the queue.

## The teaching shape

`InfraiClient` is the transport boundary. Every request names its HTTP method, sends `Authorization: Bearer` from `INFRAI_API_KEY`, and checks `{ok, data, error, metadata}` before returning. `QueueWorker` is the small reusable module: it owns queue preparation, publishing, consuming, acknowledgement, and negative acknowledgement. `NonprofitJob` is the explanatory entry point's domain input, and its `kind` makes the business choice observable rather than hiding it in a generic wrapper.

The one real gotcha is the dead-letter direction: the source queue names a separate DLQ and exhausted work is allowed to arrive there; the worker does not publish exhausted work back into `nonprofit-jobs`. In a cutover from Celery or BullMQ, run both workers against a staging queue, compare receipt and reminder counts, then switch the producer to `nonprofit-jobs`. Keep the incumbent paused but intact for rollback: point the producer back to its original queue, let the Infrai queue drain or review its DLQ, and replay only the messages selected by the team.

## Verify the business choice

The focused test uses input `donor_receipt / donor-17 / spring-reading` and expects the serialized payload to retain both the job kind and campaign. It does not call the network:

```bash
mkdir -p test-out
javac -d test-out src/main/java/example/worker/NonprofitJob.java src/test/java/example/worker/QueueWorkerTest.java
java -cp test-out example.worker.QueueWorkerTest
```

Expected result: `business decision passed: donor receipt keeps its campaign context`.

## License

MIT

## Before you deploy: Java Nonprofit Rate Limited Worker

Above is the happy path. The production checklist: The details below apply to Java Nonprofit Rate Limited Worker.

**Account & key**

**Java Nonprofit Rate Limited Worker:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Java Nonprofit Rate Limited Worker: Scheduled / background work**
- **Java Nonprofit Rate Limited Worker:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Java Nonprofit Rate Limited Worker:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
